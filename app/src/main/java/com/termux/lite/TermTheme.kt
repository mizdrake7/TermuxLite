package com.termux.lite

import androidx.compose.ui.graphics.Color
import com.termux.terminal.TerminalSession
import com.termux.terminal.TextStyle
import com.termux.view.TerminalView

@Suppress("ArrayInDataClass")
data class TerminalTheme(
    val id: String,
    val label: String,
    val isLight: Boolean,
    val bg: Int,
    val fg: Int,
    val cursor: Int,
    val chrome: Int,
    val key: Int,
    val keyActive: Int,
    val accent: Int,
    val ansi: IntArray
) {
    val bgColor: Color get() = color(bg)
    val fgColor: Color get() = color(fg)
    val chromeColor: Color get() = color(chrome)
    val keyColor: Color get() = color(key)
    val keyActiveColor: Color get() = color(keyActive)
    val accentColor: Color get() = color(accent)
}

object TermThemes {
    const val DEFAULT_ID = "paper"

    val Paper = theme(
        id = "paper",
        label = "Paper",
        light = true,
        bg = 0xFFFFFFFF.toInt(),
        fg = 0xFF000000.toInt(),
        cursor = 0xFF000000.toInt(),
        chrome = 0xFFEEEEEE.toInt(),
        key = 0xFFF5F5F5.toInt(),
        keyActive = 0xFFBDBDBD.toInt(),
        accent = 0xFF006E1C.toInt(),
        ansi = intArrayOf(
            0xFF000000.toInt(), 0xFFB00020.toInt(), 0xFF006E1C.toInt(), 0xFF7A5800.toInt(),
            0xFF0055BB.toInt(), 0xFF7A1FA2.toInt(), 0xFF006A6A.toInt(), 0xFF424242.toInt(),
            0xFF757575.toInt(), 0xFFD32F2F.toInt(), 0xFF2E7D32.toInt(), 0xFFB8860B.toInt(),
            0xFF1565C0.toInt(), 0xFF8E24AA.toInt(), 0xFF00838F.toInt(), 0xFF212121.toInt()
        )
    )

    val Dark = theme(
        id = "dark",
        label = "Dark",
        light = false,
        bg = 0xFF000000.toInt(),
        fg = 0xFFFFFFFF.toInt(),
        cursor = 0xFFFFFFFF.toInt(),
        chrome = 0xFF161616.toInt(),
        key = 0xFF242424.toInt(),
        keyActive = 0xFF3E3E3E.toInt(),
        accent = 0xFF64FFDA.toInt(),
        ansi = intArrayOf(
            0xFF9E9E9E.toInt(), 0xFFFF6B68.toInt(), 0xFF5AF78E.toInt(), 0xFFF3F99D.toInt(),
            0xFF57C7FF.toInt(), 0xFFFF6AC1.toInt(), 0xFF9AEDFE.toInt(), 0xFFF1F1F0.toInt(),
            0xFFCCCCCC.toInt(), 0xFFFF8B88.toInt(), 0xFF7AFF9E.toInt(), 0xFFFFFFB5.toInt(),
            0xFF8AD8FF.toInt(), 0xFFFF8AD1.toInt(), 0xFFB4FFFF.toInt(), 0xFFFFFFFF.toInt()
        )
    )

    val SolarizedDark = theme(
        id = "solarized-dark",
        label = "Solarized Dark",
        light = false,
        bg = 0xFF002B36.toInt(),
        fg = 0xFFFDF6E3.toInt(),
        cursor = 0xFFFDF6E3.toInt(),
        chrome = 0xFF073642.toInt(),
        key = 0xFF0E4C5C.toInt(),
        keyActive = 0xFF268BD2.toInt(),
        accent = 0xFF2AA198.toInt(),
        ansi = intArrayOf(
            0xFF93A1A1.toInt(), 0xFFFF5F56.toInt(), 0xFFA3E635.toInt(), 0xFFFFD54F.toInt(),
            0xFF4FA8E8.toInt(), 0xFFF472B6.toInt(), 0xFF2AA198.toInt(), 0xFFEEE8D5.toInt(),
            0xFFFDF6E3.toInt(), 0xFFFF7B72.toInt(), 0xFF7EE787.toInt(), 0xFFFDE047.toInt(),
            0xFF83C5F7.toInt(), 0xFFA78BFA.toInt(), 0xFF67E8F9.toInt(), 0xFFFFFFFF.toInt()
        )
    )

    val SolarizedLight = theme(
        id = "solarized-light",
        label = "Solarized Light",
        light = true,
        bg = 0xFFFDF6E3.toInt(),
        fg = 0xFF657B83.toInt(),
        cursor = 0xFF586E75.toInt(),
        chrome = 0xFFEEE8D5.toInt(),
        key = 0xFFF5EFD9.toInt(),
        keyActive = 0xFF93A1A1.toInt(),
        accent = 0xFF268BD2.toInt(),
        ansi = intArrayOf(
            0xFF073642.toInt(), 0xFFDC322F.toInt(), 0xFF859900.toInt(), 0xFFB58900.toInt(),
            0xFF268BD2.toInt(), 0xFFD33682.toInt(), 0xFF2AA198.toInt(), 0xFFEEE8D5.toInt(),
            0xFF002B36.toInt(), 0xFFCB4B16.toInt(), 0xFF586E75.toInt(), 0xFF657B83.toInt(),
            0xFF839496.toInt(), 0xFF6C71C4.toInt(), 0xFF93A1A1.toInt(), 0xFFFDF6E3.toInt()
        )
    )

    val Dracula = theme(
        id = "dracula",
        label = "Dracula",
        light = false,
        bg = 0xFF282A36.toInt(),
        fg = 0xFFFFFFFF.toInt(),
        cursor = 0xFFFFFFFF.toInt(),
        chrome = 0xFF1E1F29.toInt(),
        key = 0xFF383A59.toInt(),
        keyActive = 0xFF6272A4.toInt(),
        accent = 0xFFBD93F9.toInt(),
        ansi = intArrayOf(
            0xFF9AA5CE.toInt(), 0xFFFF5555.toInt(), 0xFF50FA7B.toInt(), 0xFFF1FA8C.toInt(),
            0xFFBD93F9.toInt(), 0xFFFF79C6.toInt(), 0xFF8BE9FD.toInt(), 0xFFF8F8F2.toInt(),
            0xFFC8D3F5.toInt(), 0xFFFF6E6E.toInt(), 0xFF69FF94.toInt(), 0xFFFFFFA5.toInt(),
            0xFFD6ACFF.toInt(), 0xFFFF92DF.toInt(), 0xFFA4FFFF.toInt(), 0xFFFFFFFF.toInt()
        )
    )

    val NeonGrass = theme(
        id = "neon-grass",
        label = "Neon Grass",
        light = false,
        bg = 0xFF000000.toInt(),
        fg = 0xFF5AE85C.toInt(),
        cursor = 0xFF78FF7A.toInt(),
        chrome = 0xFF0A0F0A.toInt(),
        key = 0xFF131D13.toInt(),
        keyActive = 0xFF213621.toInt(),
        accent = 0xFF5AE85C.toInt(),
        ansi = intArrayOf(
            0xFF1E281E.toInt(), 0xFFFF6B6B.toInt(), 0xFF5AE85C.toInt(), 0xFFD4E868.toInt(),
            0xFF56B6F7.toInt(), 0xFFD68CFF.toInt(), 0xFF4CE8B8.toInt(), 0xFFCBE8CB.toInt(),
            0xFF5E7A60.toInt(), 0xFFFF8A8A.toInt(), 0xFF78FF7A.toInt(), 0xFFE6F584.toInt(),
            0xFF7ECAFF.toInt(), 0xFFE3AEFF.toInt(), 0xFF7AF5D0.toInt(), 0xFFEAFAEA.toInt()
        )
    )

    val TermiusDark = theme(
        id = "termius-dark",
        label = "Termius Dark",
        light = false,
        bg = 0xFF141824.toInt(),
        fg = 0xFFE6EDF3.toInt(),
        cursor = 0xFF00D084.toInt(),
        chrome = 0xFF0F131D.toInt(),
        key = 0xFF1D2436.toInt(),
        keyActive = 0xFF2B3550.toInt(),
        accent = 0xFF00D084.toInt(),
        ansi = intArrayOf(
            0xFF2A3248.toInt(), 0xFFFF5E7E.toInt(), 0xFF00D084.toInt(), 0xFFF5C563.toInt(),
            0xFF56A8F5.toInt(), 0xFFC792EA.toInt(), 0xFF4DD0E1.toInt(), 0xFFD7E0EA.toInt(),
            0xFF5C6886.toInt(), 0xFFFF8099.toInt(), 0xFF39E5A0.toInt(), 0xFFFFD87D.toInt(),
            0xFF7EC0FF.toInt(), 0xFFDBB2FF.toInt(), 0xFF7CE7F5.toInt(), 0xFFFFFFFF.toInt()
        )
    )

    val TokyoNight = theme(
        id = "tokyo-night",
        label = "Tokyo Night",
        light = false,
        bg = 0xFF1A1B26.toInt(),
        fg = 0xFFC0CAF5.toInt(),
        cursor = 0xFFC0CAF5.toInt(),
        chrome = 0xFF15161E.toInt(),
        key = 0xFF24283B.toInt(),
        keyActive = 0xFF414868.toInt(),
        accent = 0xFF7AA2F7.toInt(),
        ansi = intArrayOf(
            0xFF32344A.toInt(), 0xFFF7768E.toInt(), 0xFF9ECE6A.toInt(), 0xFFE0AF68.toInt(),
            0xFF7AA2F7.toInt(), 0xFFBB9AF7.toInt(), 0xFF7DCFFF.toInt(), 0xFFA9B1D6.toInt(),
            0xFF565F89.toInt(), 0xFFFF899D.toInt(), 0xFF9FE044.toInt(), 0xFFFABA4A.toInt(),
            0xFF8DB0FF.toInt(), 0xFFC7A9FF.toInt(), 0xFFA4DAFF.toInt(), 0xFFC0CAF5.toInt()
        )
    )

    val CatppuccinMocha = theme(
        id = "catppuccin-mocha",
        label = "Catppuccin",
        light = false,
        bg = 0xFF1E1E2E.toInt(),
        fg = 0xFFCDD6F4.toInt(),
        cursor = 0xFFF5E0DC.toInt(),
        chrome = 0xFF181825.toInt(),
        key = 0xFF313244.toInt(),
        keyActive = 0xFF45475A.toInt(),
        accent = 0xFFCBA6F7.toInt(),
        ansi = intArrayOf(
            0xFF45475A.toInt(), 0xFFF38BA8.toInt(), 0xFFA6E3A1.toInt(), 0xFFF9E2AF.toInt(),
            0xFF89B4FA.toInt(), 0xFFF5C2E7.toInt(), 0xFF94E2D5.toInt(), 0xFFBAC2DE.toInt(),
            0xFF585B70.toInt(), 0xFFF38BA8.toInt(), 0xFFA6E3A1.toInt(), 0xFFF9E2AF.toInt(),
            0xFF89B4FA.toInt(), 0xFFF5C2E7.toInt(), 0xFF94E2D5.toInt(), 0xFFA6ADC8.toInt()
        )
    )

    val Nord = theme(
        id = "nord",
        label = "Nord",
        light = false,
        bg = 0xFF2E3440.toInt(),
        fg = 0xFFD8DEE9.toInt(),
        cursor = 0xFFECEFF4.toInt(),
        chrome = 0xFF242933.toInt(),
        key = 0xFF3B4252.toInt(),
        keyActive = 0xFF4C566A.toInt(),
        accent = 0xFF88C0D0.toInt(),
        ansi = intArrayOf(
            0xFF3B4252.toInt(), 0xFFBF616A.toInt(), 0xFFA3BE8C.toInt(), 0xFFEBCB8B.toInt(),
            0xFF81A1C1.toInt(), 0xFFB48EAD.toInt(), 0xFF88C0D0.toInt(), 0xFFE5E9F0.toInt(),
            0xFF4C566A.toInt(), 0xFFD06F79.toInt(), 0xFFB1D196.toInt(), 0xFFF0D399.toInt(),
            0xFF88C0D0.toInt(), 0xFFC89EC0.toInt(), 0xFF8FBCBB.toInt(), 0xFFECEFF4.toInt()
        )
    )

    val NordLight = theme(
        id = "nord-light",
        label = "Nord Light",
        light = true,
        bg = 0xFFECEFF4.toInt(),
        fg = 0xFF2E3440.toInt(),
        cursor = 0xFF4C566A.toInt(),
        chrome = 0xFFE5E9F0.toInt(),
        key = 0xFFD8DEE9.toInt(),
        keyActive = 0xFFB8C2D1.toInt(),
        accent = 0xFF5E81AC.toInt(),
        ansi = intArrayOf(
            0xFF2E3440.toInt(), 0xFFBF616A.toInt(), 0xFF5B8A4E.toInt(), 0xFFB57614.toInt(),
            0xFF5E81AC.toInt(), 0xFF9B6894.toInt(), 0xFF2F7E79.toInt(), 0xFF4C566A.toInt(),
            0xFF4C566A.toInt(), 0xFFAD4B55.toInt(), 0xFF4D7A41.toInt(), 0xFF9D640E.toInt(),
            0xFF4C6F99.toInt(), 0xFF865780.toInt(), 0xFF266D69.toInt(), 0xFF3B4252.toInt()
        )
    )

    val Monokai = theme(
        id = "monokai",
        label = "Monokai",
        light = false,
        bg = 0xFF272822.toInt(),
        fg = 0xFFF8F8F2.toInt(),
        cursor = 0xFFF8F8F0.toInt(),
        chrome = 0xFF1E1F1A.toInt(),
        key = 0xFF3E3D32.toInt(),
        keyActive = 0xFF75715E.toInt(),
        accent = 0xFFA6E22E.toInt(),
        ansi = intArrayOf(
            0xFF3E3D32.toInt(), 0xFFF92672.toInt(), 0xFFA6E22E.toInt(), 0xFFF4BF75.toInt(),
            0xFF66D9EF.toInt(), 0xFFAE81FF.toInt(), 0xFFA1EFE4.toInt(), 0xFFF8F8F2.toInt(),
            0xFF75715E.toInt(), 0xFFFF5995.toInt(), 0xFFB6E354.toInt(), 0xFFFEED6C.toInt(),
            0xFF8CEDFF.toInt(), 0xFFC5A3FF.toInt(), 0xFFB9F7EE.toInt(), 0xFFFDFFF1.toInt()
        )
    )

    val GruvboxDark = theme(
        id = "gruvbox-dark",
        label = "Gruvbox Dark",
        light = false,
        bg = 0xFF282828.toInt(),
        fg = 0xFFEBDBB2.toInt(),
        cursor = 0xFFEBDBB2.toInt(),
        chrome = 0xFF1D2021.toInt(),
        key = 0xFF3C3836.toInt(),
        keyActive = 0xFF504945.toInt(),
        accent = 0xFFFABD2F.toInt(),
        ansi = intArrayOf(
            0xFF3C3836.toInt(), 0xFFCC241D.toInt(), 0xFF98971A.toInt(), 0xFFD79921.toInt(),
            0xFF458588.toInt(), 0xFFB16286.toInt(), 0xFF689D6A.toInt(), 0xFFA89984.toInt(),
            0xFF928374.toInt(), 0xFFFB4934.toInt(), 0xFFB8BB26.toInt(), 0xFFFABD2F.toInt(),
            0xFF83A598.toInt(), 0xFFD3869B.toInt(), 0xFF8EC07C.toInt(), 0xFFEBDBB2.toInt()
        )
    )

    val OneDark = theme(
        id = "one-dark",
        label = "One Dark",
        light = false,
        bg = 0xFF282C34.toInt(),
        fg = 0xFFABB2BF.toInt(),
        cursor = 0xFF528BFF.toInt(),
        chrome = 0xFF21252B.toInt(),
        key = 0xFF323842.toInt(),
        keyActive = 0xFF4B5263.toInt(),
        accent = 0xFF61AFEF.toInt(),
        ansi = intArrayOf(
            0xFF3E4452.toInt(), 0xFFE06C75.toInt(), 0xFF98C379.toInt(), 0xFFE5C07B.toInt(),
            0xFF61AFEF.toInt(), 0xFFC678DD.toInt(), 0xFF56B6C2.toInt(), 0xFFABB2BF.toInt(),
            0xFF5C6370.toInt(), 0xFFEB838B.toInt(), 0xFFABD28E.toInt(), 0xFFEDCD91.toInt(),
            0xFF7BC0F5.toInt(), 0xFFD38EE8.toInt(), 0xFF6FC7D2.toInt(), 0xFFFFFFFF.toInt()
        )
    )

    val all: List<TerminalTheme> = listOf(
        Paper, Dark,
        NeonGrass, TermiusDark,
        TokyoNight, CatppuccinMocha,
        Nord, NordLight,
        Dracula, Monokai,
        GruvboxDark, OneDark,
        SolarizedDark, SolarizedLight
    )

    fun byId(id: String?): TerminalTheme = all.firstOrNull { it.id == id } ?: Paper

    fun apply(
        session: TerminalSession?,
        view: TerminalView?,
        theme: TerminalTheme = AppState.theme
    ) {
        view?.setBackgroundColor(theme.bg)
        if (session == null) return
        try {
            val emulator = session.emulator ?: return
            val colors = emulator.mColors.mCurrentColors
            colors[TextStyle.COLOR_INDEX_FOREGROUND] = theme.fg
            colors[TextStyle.COLOR_INDEX_BACKGROUND] = theme.bg
            colors[TextStyle.COLOR_INDEX_CURSOR] = theme.cursor
            for (i in theme.ansi.indices) {
                colors[i] = theme.ansi[i]
            }
        } catch (_: Exception) {
            session.write(osc(10, theme.fg))
            session.write(osc(11, theme.bg))
            session.write(osc(12, theme.cursor))
        }
        view?.onScreenUpdated()
    }

    fun lock(session: TerminalSession?, view: TerminalView?) {
        if (view == null || session == null) return
        apply(session, view)
    }

    private fun osc(n: Int, argb: Int): String {
        return "\u001b]$n;${hex(argb)}\u0007"
    }

    private fun hex(argb: Int): String {
        return String.format("#%06X", argb and 0x00FFFFFF)
    }

    private fun theme(
        id: String,
        label: String,
        light: Boolean,
        bg: Int,
        fg: Int,
        cursor: Int,
        chrome: Int,
        key: Int,
        keyActive: Int,
        accent: Int,
        ansi: IntArray
    ) = TerminalTheme(id, label, light, bg, fg, cursor, chrome, key, keyActive, accent, ansi)
}

fun color(argb: Int): Color = Color(argb.toLong() and 0xFFFFFFFFL)
