package com.termux.lite

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.wifi.WifiManager
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class TermuxLiteService : Service() {

    private val binder = LocalBinder()
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var paths: Paths

    private val holders = mutableListOf<SessionHolder>()
    private var nextId = 1
    private var currentId = -1

    var terminalView: TerminalView? = null
    var onExitRequested: (() -> Unit)? = null
    private var stopping = false
    private var bootstrapStarted = false
    private val bootstrapCancel = AtomicBoolean(false)
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var lastBellAtMs = 0L
    private var lastNotifRunning = -1
    private var lastNotifWakeHeld = false

    val session: TerminalSession?
        get() = currentHolder()?.session

    inner class LocalBinder : Binder() {
        fun getService(): TermuxLiteService = this@TermuxLiteService
    }

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        AppState.loadFromPrefs()
        paths = Paths(this)
        createChannel()
        postNotification(0)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP || action == ACTION_TERMUX_STOP) {
            requestFullStop()
            return START_NOT_STICKY
        }
        // A new start means the user wants the service alive. Clear a previous
        // stop that did not actually destroy this instance (still bound).
        stopping = false
        when (action) {
            ACTION_NEW -> {
                if (AppState.bootstrap is BootstrapState.Ready) {
                    createSession()
                } else {
                    ensureBootstrapThenSession()
                }
            }
            ACTION_SELECT_SESSION -> {
                val targetId = intent.getIntExtra(EXTRA_SESSION_ID, -1)
                if (targetId != -1) switchSession(targetId)
            }
            ACTION_CYCLE -> cycleSession()
            ACTION_WAKE_LOCK, ACTION_TERMUX_WAKE_LOCK -> acquireWakeLock()
            ACTION_WAKE_UNLOCK, ACTION_TERMUX_WAKE_UNLOCK -> releaseWakeLock()
            else -> ensureBootstrapThenSession()
        }
        if (!stopping) {
            postNotification()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        stopping = true
        releaseWakeLock()
        holders.forEach { it.session.finishIfRunning() }
        holders.clear()
        currentId = -1
        AppState.sessions = emptyList()
        terminalView = null
        worker.shutdownNow()
        super.onDestroy()
    }

    fun attachView(tv: TerminalView) {
        terminalView = tv
        if (stopping) return
        val current = session
        if (current != null) {
            val previous = tv.mTermSession
            if (previous !== current) {
                previous?.emulator?.onFocusChanged(false)
            }
            current.updateTerminalSessionClient(SessionClient())
            if (previous !== current) {
                tv.attachSession(current)
                TermThemes.apply(current, tv)
            }
            tv.onScreenUpdated()
            (tv.parent as? TerminalScrollHost)?.syncScrollWithTerminal()
            current.emulator?.onFocusChanged(tv.hasWindowFocus() && tv.isFocusable)
        } else if (AppState.bootstrap is BootstrapState.Ready) {
            createSession()
        }
    }

    fun detachView(tv: TerminalView?) {
        if (tv == null || terminalView !== tv) return
        terminalView = null
    }

    fun retryBootstrap() {
        bootstrapCancel.set(false)
        bootstrapStarted = false
        AppState.bootstrap = BootstrapState.Starting
        ensureBootstrapThenSession()
    }

    fun cancelBootstrap() {
        bootstrapCancel.set(true)
    }

    fun pasteClipboard() {
        pasteFromClipboard(session)
    }

    private fun pasteFromClipboard(target: TerminalSession?) {
        if (target == null) return
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val text = clip.getItemAt(0).coerceToText(this)?.toString()?.takeIf { it.isNotEmpty() } ?: return
            val emulator = target.emulator
            if (emulator != null) {
                emulator.paste(text)
            } else {
                target.write(text)
            }
        }
    }

    private fun isWakeLockHeld(): Boolean = wakeLock?.isHeld == true

    @Suppress("DEPRECATION")
    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "com.termux.lite:wakelock").apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.let { if (!it.isHeld) it.acquire() }
        } catch (_: Exception) {
        }
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wm != null && wifiLock == null) {
                val mode = if (Build.VERSION.SDK_INT >= 29) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "com.termux.lite:wifilock").apply {
                    setReferenceCounted(false)
                }
            }
            wifiLock?.let { if (!it.isHeld) it.acquire() }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
        try {
            wifiLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wifiLock = null
    }

    fun renameSession(id: Int, name: String) {
        val holder = holders.find { it.id == id } ?: return
        holder.customName = name.trim().ifEmpty { null }
        publishSessions()
    }

    fun cycleSession(delta: Int = 1) {
        if (holders.isEmpty()) return
        val idx = holders.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val targetIdx = Math.floorMod(idx + delta, holders.size)
        switchSession(holders[targetIdx].id)
    }

    fun switchToSessionIndex(index: Int) {
        val holder = holders.getOrNull(index) ?: return
        switchSession(holder.id)
    }

    fun restartLoginSession() {
        if (stopping) return
        if (AppState.bootstrap !is BootstrapState.Ready) return
        val old = currentHolder()
        addSessionInternal(Paths.GUEST_HOME)
        if (old != null) {
            holders.remove(old)
            old.session.finishIfRunning()
        }
        attachCurrent()
        publishSessions()
    }

    fun createSession(): Boolean {
        // Plus / notification New are explicit "keep running" requests.
        stopping = false
        if (AppState.bootstrap !is BootstrapState.Ready) return false
        if (holders.size >= MAX_SESSIONS) return false
        if (!paths.isReady()) return false
        val current = session
        val cwd = resolveNewSessionWorkingDirectory(
            sessionCwd = current?.cwd,
            initialCwd = current?.initialCwd,
            shellPid = current?.pid ?: -1,
            defaultHome = Paths.GUEST_HOME
        )
        addSessionInternal(cwd)
        attachCurrent()
        publishSessions()
        return true
    }

    fun switchSession(id: Int) {
        if (holders.none { it.id == id }) return
        currentId = id
        attachCurrent()
        publishSessions()
    }

    fun closeSession(id: Int) {
        if (stopping) return
        val holder = holders.find { it.id == id } ?: return
        val wasCurrent = holder.id == currentId
        holders.remove(holder)
        holder.session.finishIfRunning()
        if (holders.isEmpty()) {
            requestFullStop()
            return
        }
        if (wasCurrent) {
            val next = holders.firstOrNull { it.session.isRunning } ?: holders.first()
            currentId = next.id
        }
        attachCurrent()
        publishSessions()
    }

    fun closeIfFinished(session: TerminalSession) {
        val run = Runnable {
            if (stopping) return@Runnable
            // Only act on sessions we actually own — never fall back to the
            // current holder or we would close an unrelated session.
            val holder = holders.find { it.session === session } ?: return@Runnable
            if (holder.session.isRunning) return@Runnable
            val others = holders.filter { it.id != holder.id }
            if (others.isEmpty()) {
                requestFullStop()
                return@Runnable
            }
            val wasCurrent = holder.id == currentId
            holders.remove(holder)
            holder.session.finishIfRunning()
            if (wasCurrent) {
                val next = others.firstOrNull { it.session.isRunning } ?: others.first()
                currentId = next.id
            }
            attachCurrent()
            publishSessions()
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            run.run()
        } else {
            main.post(run)
        }
    }

    private fun findActivity(context: Context?): Activity? {
        var ctx = context ?: return null
        while (ctx is android.content.ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    fun reapplyTheme() {
        holders.forEach { holder ->
            val view = if (holder.id == currentId) terminalView else null
            TermThemes.apply(holder.session, view)
        }
        terminalView?.onScreenUpdated()
    }

    fun jumpToPrompt(previous: Boolean): Boolean {
        val tv = terminalView ?: return false
        val current = session ?: return false
        val emulator = current.emulator ?: return false
        if (emulator.isAlternateBufferActive) return false
        val anchorRow = tv.topRow
        val target = if (previous) {
            PromptNavigator.findPreviousPromptRow(emulator.screen, anchorRow)
        } else {
            PromptNavigator.findNextPromptRow(emulator.screen, anchorRow)
        } ?: return false
        tv.topRow = target
        tv.invalidate()
        (tv.parent as? TerminalScrollHost)?.syncScrollWithTerminal()
        return true
    }

    private fun currentHolder(): SessionHolder? = holders.find { it.id == currentId }

    private fun addSessionInternal(cwd: String = Paths.GUEST_HOME): SessionHolder {
        paths.home.mkdirs()
        paths.tmp.mkdirs()
        if (StoragePermission.has(this)) {
            StorageSetup.setup(this)
        }

        val env = arrayOf(
            "TERM=xterm-256color",
            "COLORTERM=truecolor",
            "HOME=${Paths.GUEST_HOME}",
            "PREFIX=${Paths.GUEST_PREFIX}",
            "PATH=${Paths.GUEST_PREFIX}/bin",
            "TMPDIR=${Paths.GUEST_TMP}",
            "LANG=en_US.UTF-8",
            "TERMUX_VERSION=${BuildConfig.VERSION_NAME}",
            "TERMUX_APP__PACKAGE_NAME=com.termux",
            "TERMUX_APP_PACKAGE_MANAGER=apt",
            "TERMUX__USER_ID=${Process.myUid() / 100000}",
            "EXTERNAL_STORAGE=/sdcard"
        ) + AndroidEnv.sessionEnvExtras()

        val shell = paths.guestShell()
        val s = TerminalSession(
            shell,
            cwd,
            arrayOf(shell),
            env,
            TRANSCRIPT_ROWS,
            SessionClient()
        )
        val holder = SessionHolder(nextId++, s)
        holders.add(holder)
        currentId = holder.id
        return holder
    }

    private fun attachCurrent() {
        val tv = terminalView ?: return
        val previous = tv.mTermSession
        val current = session ?: return
        if (previous !== current) {
            previous?.emulator?.onFocusChanged(false)
        }
        current.updateTerminalSessionClient(SessionClient())
        tv.attachSession(current)
        TermThemes.apply(current, tv)
        tv.onScreenUpdated()
        (tv.parent as? TerminalScrollHost)?.syncScrollWithTerminal()
        current.emulator?.onFocusChanged(tv.hasWindowFocus() && tv.isFocusable)
    }

    private fun sessionLabel(holder: SessionHolder): String {
        val custom = holder.customName?.trim()?.takeIf { it.isNotEmpty() }
        val named = holder.session.mSessionName?.trim()?.takeIf { it.isNotEmpty() }
        val osc = holder.session.title?.trim()?.takeIf { it.isNotEmpty() }
        val cwd = cwdLabel(holder.session)
        val name = custom ?: named ?: osc ?: cwd ?: "login"
        val suffix = if (holder.session.isRunning) "" else " (exit)"
        return "$name$suffix"
    }

    private fun cwdLabel(session: TerminalSession): String? {
        val cwd = session.cwd ?: return null
        val home = Paths.GUEST_HOME
        return when {
            cwd == home || cwd == "$home/" -> "~"
            cwd.startsWith("$home/") -> "~/" + cwd.removePrefix("$home/")
            else -> cwd.trimEnd('/').substringAfterLast('/')
        }
    }

    private fun publishSessions() {
        val runningCount = holders.count { it.session.isRunning }
        AppState.sessions = holders.mapIndexed { i, h ->
            val label = sessionLabel(h)
            SessionInfo(
                id = h.id,
                title = "${i + 1}. $label",
                label = label,
                running = h.session.isRunning,
                selected = h.id == currentId,
                canClose = true
            )
        }
        if (stopping) return
        val wakeHeld = isWakeLockHeld()
        if (runningCount != lastNotifRunning || wakeHeld != lastNotifWakeHeld) {
            postNotification(runningCount)
        }
    }

    private fun postNotification(runningCount: Int = holders.count { it.session.isRunning }) {
        lastNotifRunning = runningCount
        lastNotifWakeHeld = isWakeLockHeld()
        startForeground(NOTIF_ID, buildNotification(runningCount))
    }

    private fun ensureBootstrapThenSession() {
        if (stopping) return
        if (AppState.bootstrap is BootstrapState.Ready) {
            if (holders.isEmpty()) createSession()
            return
        }
        if (bootstrapStarted) return
        bootstrapStarted = true
        worker.execute {
            BootstrapInstaller(paths, { bootstrapCancel.get() }) { state ->
                main.post {
                    if (stopping) return@post
                    AppState.bootstrap = state
                    if (state is BootstrapState.Ready) {
                        if (holders.isEmpty()) createSession()
                    }
                    if (state is BootstrapState.Error) {
                        bootstrapStarted = false
                    }
                }
            }.ensureReady()
        }
    }

    private fun requestFullStop() {
        stopping = true
        lastNotifRunning = -1
        lastNotifWakeHeld = false
        bootstrapCancel.set(true)
        releaseWakeLock()
        holders.forEach { it.session.finishIfRunning() }
        holders.clear()
        currentId = -1
        AppState.sessions = emptyList()
        val host = findActivity(terminalView?.context)
        val exit = onExitRequested
        onExitRequested = null
        terminalView = null
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        (getSystemService(NotificationManager::class.java))?.cancel(NOTIF_ID)
        try {
            exit?.invoke()
        } catch (_: Exception) {
        }
        if (host != null && !host.isFinishing) {
            host.finishAndRemoveTask()
        }
        stopSelf()
    }

    private inner class SessionClient : TerminalSessionClient {
        override fun onTextChanged(changedSession: TerminalSession) {
            if (changedSession !== session) return
            if (AppState.searchOpen) AppState.searchTick++
            val tv = terminalView ?: return
            tv.onScreenUpdated()
            (tv.parent as? TerminalScrollHost)?.syncScrollWithTerminal()
        }

        override fun onTitleChanged(changedSession: TerminalSession) {
            main.post { publishSessions() }
        }

        override fun onSessionFinished(finishedSession: TerminalSession) {
            if (stopping) return
            if (holders.none { it.session === finishedSession }) return
            main.post {
                if (stopping) return@post
                publishSessions()
                val status = finishedSession.exitStatus
                if (shouldAutoCloseFinishedSession(status, holders.size)) {
                    closeIfFinished(finishedSession)
                }
            }
        }

        override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            try {
                cm.setPrimaryClip(ClipData.newPlainText("terminal", text))
            } catch (_: RuntimeException) {
            }
        }

        override fun onPasteTextFromClipboard(session: TerminalSession?) {
            pasteFromClipboard(session)
        }

        override fun onBell(session: TerminalSession) {
            if (session !== this@TermuxLiteService.session) return
            val now = SystemClock.uptimeMillis()
            if (now - lastBellAtMs < 150L) return
            lastBellAtMs = now
            terminalView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }

        override fun onTerminalNotification(session: TerminalSession, title: String?, body: String) {
            if (stopping) return
            // Notify only when the session is not actively visible to the user.
            if (terminalView != null && session === this@TermuxLiteService.session) return
            main.post {
                if (stopping) return@post
                val holder = holders.find { it.session === session } ?: return@post
                val now = SystemClock.uptimeMillis()
                if (now - holder.lastAlertAtMs < 1000L) return@post
                holder.lastAlertAtMs = now

                val cleanTitle = sanitizeNotificationText(title, 100)
                    .ifEmpty { sessionLabel(holder) }
                val cleanBody = sanitizeNotificationText(body, 500)
                    .ifEmpty { "Terminal alert" }

                val openIntent = Intent(this@TermuxLiteService, TermuxLiteActivity::class.java)
                    .setAction(ACTION_SELECT_SESSION)
                    .putExtra(EXTRA_SESSION_ID, holder.id)
                    .setFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                val pi = PendingIntent.getActivity(
                    this@TermuxLiteService,
                    ALERT_NOTIF_BASE + holder.id,
                    openIntent,
                    pendingFlags()
                )
                val notif = Notification.Builder(this@TermuxLiteService, ALERT_CHANNEL_ID)
                    .setContentTitle(cleanTitle)
                    .setContentText(cleanBody)
                    .setStyle(Notification.BigTextStyle().bigText(cleanBody))
                    .setSmallIcon(android.R.drawable.stat_notify_more)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build()
                try {
                    getSystemService(NotificationManager::class.java)
                        ?.notify(ALERT_NOTIF_BASE + holder.id, notif)
                } catch (_: SecurityException) {
                }
            }
        }
        override fun onColorsChanged(changedSession: TerminalSession) {
            val view = if (changedSession === session) terminalView else null
            TermThemes.lock(changedSession, view)
        }
        override fun onTerminalCursorStateChange(state: Boolean) {}
        override fun setTerminalShellPid(session: TerminalSession, pid: Int) {
            if (stopping) return
            main.post {
                if (!stopping && holders.any { it.session === session }) {
                    publishSessions()
                }
            }
        }
        override fun getTerminalCursorStyle(): Int? = null
        override fun logError(tag: String, message: String) {}
        override fun logWarn(tag: String, message: String) {}
        override fun logInfo(tag: String, message: String) {}
        override fun logDebug(tag: String, message: String) {}
        override fun logVerbose(tag: String, message: String) {}
        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {}
        override fun logStackTrace(tag: String, e: Exception) {}
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(
            CHANNEL_ID,
            "TermuxLite session",
            NotificationManager.IMPORTANCE_LOW
        )
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)

        val alertCh = NotificationChannel(
            ALERT_CHANNEL_ID,
            "Terminal alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        nm.createNotificationChannel(alertCh)
    }

    private fun buildNotification(runningCount: Int = holders.count { it.session.isRunning }): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, TermuxLiteActivity::class.java).setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            pendingFlags()
        )
        val exit = PendingIntent.getService(
            this, 1,
            Intent(this, TermuxLiteService::class.java).setAction(ACTION_STOP),
            pendingFlags()
        )
        val newSession = PendingIntent.getService(
            this, 2,
            Intent(this, TermuxLiteService::class.java).setAction(ACTION_NEW),
            pendingFlags()
        )
        val wakeHeld = isWakeLockHeld()
        val wakeIntent = Intent(this, TermuxLiteService::class.java)
            .setAction(if (wakeHeld) ACTION_WAKE_UNLOCK else ACTION_WAKE_LOCK)
        val wakeAction = PendingIntent.getService(
            this,
            if (wakeHeld) 5 else 4,
            wakeIntent,
            pendingFlags()
        )
        val baseText = when (runningCount) {
            0 -> "no running sessions"
            1 -> "1 session running"
            else -> "$runningCount sessions running"
        }
        val text = if (wakeHeld) "$baseText (wake lock held)" else baseText
        val wakeLabel = if (wakeHeld) "Release wakelock" else "Acquire wakelock"
        val wakeIcon = if (wakeHeld) android.R.drawable.ic_lock_lock else android.R.drawable.ic_lock_idle_lock
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("TermuxLite")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .addAction(notificationAction(android.R.drawable.ic_menu_add, "New", newSession))
            .addAction(notificationAction(wakeIcon, wakeLabel, wakeAction))
            .addAction(notificationAction(android.R.drawable.ic_menu_close_clear_cancel, "Exit", exit))
            .build()
    }

    private fun notificationAction(iconRes: Int, label: String, intent: PendingIntent): Notification.Action =
        Notification.Action.Builder(Icon.createWithResource(this, iconRes), label, intent).build()

    private fun pendingFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private class SessionHolder(
        val id: Int,
        val session: TerminalSession,
        var customName: String? = null,
        var lastAlertAtMs: Long = 0L
    )

    companion object {
        const val ACTION_STOP = "com.termux.lite.STOP"
        const val ACTION_NEW = "com.termux.lite.NEW_SESSION"
        const val ACTION_SELECT_SESSION = "com.termux.lite.SELECT_SESSION"
        const val EXTRA_SESSION_ID = "session_id"
        const val ACTION_CYCLE = "com.termux.lite.CYCLE_SESSION"
        const val ACTION_WAKE_LOCK = "com.termux.lite.WAKE_LOCK"
        const val ACTION_WAKE_UNLOCK = "com.termux.lite.WAKE_UNLOCK"
        const val ACTION_TERMUX_STOP = "com.termux.service_stop"
        const val ACTION_TERMUX_WAKE_LOCK = "com.termux.service_wake_lock"
        const val ACTION_TERMUX_WAKE_UNLOCK = "com.termux.service_wake_unlock"
        const val CHANNEL_ID = "termuxlite-session"
        const val ALERT_CHANNEL_ID = "termuxlite-alerts"
        const val NOTIF_ID = 1
        const val ALERT_NOTIF_BASE = 1000
        const val TRANSCRIPT_ROWS = 5000
        private val ANSI_CSI_REGEX = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]")

        /** Strips ANSI CSI sequences / control chars and limits length for safe alert text. */
        fun sanitizeNotificationText(raw: String?, maxLength: Int): String {
            if (raw.isNullOrEmpty() || maxLength <= 0) return ""
            val cleaned = raw.replace(ANSI_CSI_REGEX, "")
            val sb = StringBuilder(minOf(cleaned.length, maxLength))
            var prevSpace = false
            for (ch in cleaned) {
                val code = ch.code
                if (code == 0x1B || code in 0x00..0x1F || code in 0x7F..0x9F) {
                    if (ch == '\n' || ch == '\r' || ch == '\t') {
                        if (!prevSpace && sb.isNotEmpty()) {
                            sb.append(' ')
                            prevSpace = true
                        }
                    }
                    continue
                }
                sb.append(ch)
                prevSpace = ch == ' '
                if (sb.length >= maxLength) break
            }
            return sb.toString().trim()
        }
    }
}

internal fun shouldAutoCloseFinishedSession(exitStatus: Int, sessionCount: Int): Boolean {
    return sessionCount <= 1 || exitStatus == 0 || exitStatus == 130
}

internal fun resolveNewSessionWorkingDirectory(
    sessionCwd: String?,
    initialCwd: String?,
    shellPid: Int,
    defaultHome: String,
    isDir: (String) -> Boolean = { File(it).isDirectory }
): String {
    val candidate = when {
        shellPid > 0 -> sessionCwd
        shellPid == 0 -> initialCwd
        else -> null
    }?.trim()?.takeIf { it.isNotEmpty() }
    return if (candidate != null && isDir(candidate)) candidate else defaultHome
}
