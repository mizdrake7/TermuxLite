package com.termux.lite

import android.content.Context
import android.content.SharedPreferences
import android.util.TypedValue
import kotlin.math.roundToInt

data class FontBounds(val minPx: Int, val defaultPx: Int, val maxPx: Int)

object FontSizing {
    const val LEGACY_DEFAULT_TEXT_SIZE = 14
    const val MAX_TEXT_SIZE = 256
    const val SCALE_STEP = 2
    const val PINCH_MIN_SCALE = 0.9f
    const val PINCH_MAX_SCALE = 1.1f

    /**
     * Computes density-scaled font bounds matching upstream Termux:
     * `min = (int)(4f * dipInPixels)`, `default = round(12 * dipInPixels)` rounded down to even,
     * `max = 256`.
     */
    fun boundsForDensity(dipInPixels: Float): FontBounds {
        val safeDip = if (dipInPixels.isFinite() && dipInPixels > 0f) dipInPixels else 1f
        val min = (4f * safeDip).toInt().coerceIn(4, MAX_TEXT_SIZE)
        var def = (12f * safeDip).roundToInt()
        if (def % 2 == 1) def--
        def = def.coerceIn(min, MAX_TEXT_SIZE)
        return FontBounds(minPx = min, defaultPx = def, maxPx = MAX_TEXT_SIZE)
    }

    /** Steps font size by [SCALE_STEP] pixels (matching upstream `changeFontSize`), clamped to bounds. */
    fun step(currentPx: Int, increase: Boolean, bounds: FontBounds): Int {
        val delta = if (increase) SCALE_STEP else -SCALE_STEP
        return (currentPx + delta).coerceIn(bounds.minPx, bounds.maxPx)
    }

    /**
     * Resolves initial pixel font size on startup/upgrade:
     * unset values or the legacy unscaled 14px default upgrade to [bounds.defaultPx],
     * while custom sizes remain respected within [bounds.minPx, bounds.maxPx].
     */
    fun resolveInitialSize(storedPx: Int?, bounds: FontBounds, alreadyMigrated: Boolean): Int {
        if (storedPx == null) return bounds.defaultPx
        if (!alreadyMigrated && storedPx == LEGACY_DEFAULT_TEXT_SIZE && bounds.defaultPx > LEGACY_DEFAULT_TEXT_SIZE) {
            return bounds.defaultPx
        }
        return storedPx.coerceIn(bounds.minPx, bounds.maxPx)
    }
}

object Prefs {
    const val NAME = "termuxlite"
    const val KEY_TEXT_SIZE = "text_size"
    const val KEY_FONT_MIGRATED = "font_density_migrated"
    const val KEY_THEME = "theme_id"
    const val KEY_FONT = "font_id"
    const val KEY_EXTRA_KEYS = "extra_keys"
    const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    const val KEY_VOLUME_UP_CTRL = "volume_up_ctrl"

    const val MAX_TEXT_SIZE = FontSizing.MAX_TEXT_SIZE

    @Volatile
    var bounds: FontBounds = FontBounds(minPx = 12, defaultPx = 36, maxPx = MAX_TEXT_SIZE)
        private set

    val minTextSize: Int get() = bounds.minPx
    val defaultTextSize: Int get() = bounds.defaultPx
    val maxTextSize: Int get() = bounds.maxPx

    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        val appContext = context.applicationContext
        val dipInPixels = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            1f,
            appContext.resources.displayMetrics
        )
        bounds = FontSizing.boundsForDensity(dipInPixels)
        if (!::sp.isInitialized) {
            sp = appContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            val alreadyMigrated = sp.getBoolean(KEY_FONT_MIGRATED, false)
            if (!alreadyMigrated) {
                val stored = if (sp.contains(KEY_TEXT_SIZE)) sp.getInt(KEY_TEXT_SIZE, bounds.defaultPx) else null
                val resolved = FontSizing.resolveInitialSize(stored, bounds, alreadyMigrated = false)
                val editor = sp.edit().putBoolean(KEY_FONT_MIGRATED, true)
                if (stored != null && resolved != stored) {
                    editor.putInt(KEY_TEXT_SIZE, resolved)
                }
                editor.apply()
            }
        }
    }

    var textSize: Int
        get() = sp.getInt(KEY_TEXT_SIZE, bounds.defaultPx).coerceIn(bounds.minPx, bounds.maxPx)
        set(value) {
            sp.edit().putInt(KEY_TEXT_SIZE, value.coerceIn(bounds.minPx, bounds.maxPx)).apply()
        }

    fun stepFontSize(currentPx: Int, increase: Boolean): Int =
        FontSizing.step(currentPx, increase, bounds)

    var themeId: String
        get() = sp.getString(KEY_THEME, TermThemes.DEFAULT_ID) ?: TermThemes.DEFAULT_ID
        set(value) {
            sp.edit().putString(KEY_THEME, value).apply()
        }

    var fontId: String
        get() = TermFonts.byId(sp.getString(KEY_FONT, TermFonts.DEFAULT_ID)).id
        set(value) {
            sp.edit().putString(KEY_FONT, TermFonts.byId(value).id).apply()
        }

    var extraKeys: Boolean
        get() = sp.getBoolean(KEY_EXTRA_KEYS, true)
        set(value) {
            sp.edit().putBoolean(KEY_EXTRA_KEYS, value).apply()
        }

    var keepScreenOn: Boolean
        get() = sp.getBoolean(KEY_KEEP_SCREEN_ON, false)
        set(value) {
            sp.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()
        }

    var volumeUpCtrl: Boolean
        get() = sp.getBoolean(KEY_VOLUME_UP_CTRL, false)
        set(value) {
            sp.edit().putBoolean(KEY_VOLUME_UP_CTRL, value).apply()
        }
}
