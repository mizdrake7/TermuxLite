# ⚡ Termux LITE

Lightweight, drop-in `com.termux` terminal emulator (`arm64-v8a`) built with **Jetpack Compose**, a zero-bloat VT terminal engine, and a native C/Rust core.

### ✨ Features & Highlights
- 🪶 **Lightweight (~3.6 MB Release APK):** Zero-dependency Kotlin UI + Java terminal engine + C/Rust JNI core (`233` unit tests).
- 🚀 **100% Jetpack Compose:** Pure declarative Kotlin UI with zero XML view hierarchies for fast startup and low memory usage.
- 📂 **Session CWD Inheritance:** Opening a new session from the drawer, top bar, shortcut, or notification starts in the active session's current directory (`/proc/<pid>/cwd`), matching official F-Droid Termux.
- 🖥️ **Modern VT Capabilities:**
  - **Kitty Keyboard Protocol (`CSI > 1 u` / `CSI ? u`):** Disambiguates modified keys (`Shift+Enter`, `Ctrl+Enter`, `Ctrl+/`, `Esc`, etc.) for modern TUIs and AI coding CLIs.
  - **Synchronized Output (`DECSET 2026` + `DECRQM`) & Focus Events (`DECSET 1004`):** Flicker-free atomic TUI redraws (`200 ms` timeout) and focus-in/out reporting (`\033[I` / `\033[O`).
  - **Semantic Prompts (`OSC 133`) & Terminal Alerts (`OSC 9` / `OSC 777;notify`):** Jump between prompts (`Ctrl+Shift+Up/Down`) and receive clickable alerts while backgrounded.
  - **`XTVERSION` (`CSI > q` / `CSI > 0 q`):** Responds with `DCS >|TermuxLite <version> ST` so `neovim` and `tmux` auto-detect terminal capabilities.
  - **Fast Text, Search & Selection:** `64 KB` PTY buffer, `DECSET 1003` + middle/right mouse button tracking, in-terminal regex/case search (`Ctrl+Shift+F`), double-tap word & triple-tap line selection, `Select all`, margin-trimmed copy, optional `Copy 1-line`, and instant paste.
- 🔗 **Smart Link Tap:** Tap any URL type — `https`, `x.com`/`twitter.com` status (full tweet id), Markdown `[text](url)`, `(https://…)`, `<url>`, `www.`, `magnet:`, or `ssh://` — including links split across wrapped rows. Tapping the label text opens the href behind it.
- ⌨️ **Power Keyboard & Service Controls:** Hardware shortcuts (`Ctrl+Alt+C/N/P/V/K/M/1–8/+/-`, `Ctrl+Shift+C/V/F/Up/Down`), optional **Volume Up as Ctrl** toggle, notification wake lock, and `termux-wake-lock` / `termux-wake-unlock` compatibility.
- 🔤 **Live Terminal Fonts & Themes:** JetBrains Mono (no ligatures) by default plus Intel One Mono, Hack, Inconsolata, Fira Mono, Source Code Pro, Ubuntu Mono, IBM Plex Mono, and system mono — plus instant live theme switching and full `mdpi`–`xxxhdpi` + adaptive launcher icons.

---

### 📊 Real-Time SLOC Breakdown

<!-- SLOC_START -->
| Language | Files | Code (SLOC) | Comments | Blanks | Total Lines | % of Code |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Java** | 44 | 9,078 | 1,860 | 1,459 | 12,397 | 56.3% |
| **Kotlin** | 38 | 5,758 | 180 | 530 | 6,468 | 35.7% |
| **Rust** | 4 | 500 | 5 | 70 | 575 | 3.1% |
| **Python** | 2 | 238 | 12 | 39 | 289 | 1.5% |
| **C/C++** | 1 | 188 | 6 | 24 | 218 | 1.2% |
| **XML** | 9 | 154 | 1 | 14 | 169 | 1.0% |
| **Gradle (Groovy/Kotlin)** | 3 | 115 | 7 | 18 | 140 | 0.7% |
| **Shell** | 1 | 27 | 6 | 13 | 46 | 0.2% |
| **Properties** | 3 | 21 | 0 | 2 | 23 | 0.1% |
| **Proguard** | 1 | 19 | 0 | 3 | 22 | 0.1% |
| **TOML** | 1 | 18 | 0 | 3 | 21 | 0.1% |
| **Total** | **107** | **16,116** | **2,077** | **2,175** | **20,368** | **100%** |
<!-- SLOC_END -->

---

## 📜 License

- [GNU General Public License v3.0](LICENSE)

