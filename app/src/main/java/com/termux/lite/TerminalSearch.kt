package com.termux.lite

import com.termux.terminal.TerminalBuffer
import com.termux.terminal.TerminalEmulator
import com.termux.terminal.WcWidth
import com.termux.view.TerminalHighlighter
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

data class SearchHighlightSpan(
    val rowOffset: Int,
    val startCol: Int,
    val endCol: Int
)

data class SearchMatch(
    val anchorScrolledRows: Long,
    val focusRow: Int,
    val spans: List<SearchHighlightSpan>
)

data class SearchQuery(
    val text: String,
    val matchCase: Boolean = false,
    val regex: Boolean = false
)

data class SearchResult(
    val matches: List<SearchMatch>,
    val error: String? = null,
    val truncated: Boolean = false
)

object TerminalSearchEngine {
    const val MAX_MATCHES = 2000

    /**
     * Searches logical lines across [buffer] (from `-activeTranscriptRows` to `cursorRow` or bottom),
     * stitching wrapped rows (`mLineWrap == true`) together so matches crossing line wraps work.
     */
    fun searchBuffer(buffer: TerminalBuffer, query: SearchQuery): SearchResult {
        if (query.text.isEmpty()) return SearchResult(emptyList())

        val pattern = try {
            val flags = if (query.matchCase) 0 else (Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
            val raw = if (query.regex) query.text else Pattern.quote(query.text)
            Pattern.compile(raw, flags)
        } catch (e: PatternSyntaxException) {
            return SearchResult(emptyList(), error = e.description ?: "Invalid regex")
        }

        val scrolledBase = buffer.scrolledRowsCount
        val minRow = -buffer.activeTranscriptRows
        val maxRow = buffer.screenRows - 1
        val matches = ArrayList<SearchMatch>()
        var truncated = false

        var row = minRow
        while (row <= maxRow && !truncated) {
            val startRow = row
            val lineText = StringBuilder()
            // Map each char offset in lineText -> (externalRow, startCol, endCol).
            val charRows = ArrayList<Int>()
            val charStartCols = ArrayList<Int>()
            val charEndCols = ArrayList<Int>()

            while (row <= maxRow) {
                val r = buffer.getRowIfAllocated(row)
                val wrapped = buffer.getLineWrap(row)
                if (r != null) {
                    val chars = r.mText
                    val used = r.spaceUsed
                    var lastNonSpace = -1
                    if (wrapped) {
                        lastNonSpace = used - 1
                    } else {
                        for (i in 0 until used) {
                            if (chars[i] != ' ') lastNonSpace = i
                        }
                    }
                    var col = 0
                    var i = 0
                    while (i <= lastNonSpace && i < used) {
                        val c = chars[i]
                        val cp = if (Character.isHighSurrogate(c) && i + 1 < used) {
                            Character.toCodePoint(c, chars[i + 1])
                        } else {
                            c.code
                        }
                        val cc = Character.charCount(cp)
                        val w = WcWidth.width(cp)
                        val colWidth = w.coerceAtLeast(1)
                        for (k in 0 until cc) {
                            if (i + k < used) {
                                lineText.append(chars[i + k])
                                charRows.add(row)
                                charStartCols.add(col)
                                charEndCols.add(col + colWidth)
                            }
                        }
                        if (w > 0) col += w
                        i += cc
                    }
                }
                row++
                if (!wrapped) break
            }

            if (lineText.isEmpty()) continue

            val matcher = pattern.matcher(lineText)
            while (matcher.find()) {
                val startIdx = matcher.start()
                val endIdx = matcher.end()
                if (endIdx <= startIdx || startIdx >= charRows.size) continue
                val lastIdx = (endIdx - 1).coerceAtMost(charRows.size - 1)
                val matchStartRow = charRows[startIdx]
                val matchEndRow = charRows[lastIdx]
                val spans = ArrayList<SearchHighlightSpan>(matchEndRow - matchStartRow + 1)
                var idx = startIdx
                var curRow = matchStartRow
                while (curRow <= matchEndRow) {
                    var spanStartCol = Int.MAX_VALUE
                    var spanEndCol = 0
                    while (idx <= lastIdx && charRows[idx] == curRow) {
                        val sc = charStartCols[idx]
                        val ec = charEndCols[idx]
                        if (sc < spanStartCol) spanStartCol = sc
                        if (ec > spanEndCol) spanEndCol = ec
                        idx++
                    }
                    if (spanStartCol <= spanEndCol && spanStartCol != Int.MAX_VALUE) {
                        spans.add(
                            SearchHighlightSpan(
                                rowOffset = curRow - matchStartRow,
                                startCol = spanStartCol,
                                endCol = spanEndCol
                            )
                        )
                    }
                    curRow++
                }
                if (spans.isNotEmpty()) {
                    if (matches.size >= MAX_MATCHES) {
                        truncated = true
                        break
                    }
                    matches.add(
                        SearchMatch(
                            anchorScrolledRows = scrolledBase,
                            focusRow = matchStartRow,
                            spans = spans
                        )
                    )
                }
            }
            // Unused startRow keeps outer loop readable
            if (startRow == row) row++
        }

        return SearchResult(matches = matches, truncated = truncated)
    }
}

/** Highlights active search matches on [TerminalView] using the current theme accent colors. */
class SearchHighlighter : TerminalHighlighter {
    @Volatile
    var matches: List<SearchMatch> = emptyList()
    @Volatile
    var activeIndex: Int = -1
    @Volatile
    var activeBg: Int = 0xFFFFB300.toInt()
    @Volatile
    var activeFg: Int = 0xFF111111.toInt()
    @Volatile
    var matchBg: Int = 0x66FFB300
    @Volatile
    var matchFg: Int = 0xFFFFFFFF.toInt()

    private var currentBuffer: TerminalBuffer? = null
    private var scrolledNow: Long = 0L

    override fun onPrepareRender(emulator: TerminalEmulator): Boolean {
        if (matches.isEmpty()) return false
        val buf = emulator.screen
        currentBuffer = buf
        scrolledNow = buf.scrolledRowsCount
        return true
    }

    override fun getHighlights(emulator: TerminalEmulator, row: Int, out: IntArray): Int {
        val list = matches
        if (list.isEmpty()) return 0
        var written = 0
        val max = TerminalHighlighter.MAX_HIGHLIGHTS_PER_ROW
        for (i in list.indices) {
            if (written >= max) break
            val m = list[i]
            val delta = (scrolledNow - m.anchorScrolledRows).toInt()
            val shiftedFocusRow = m.focusRow - delta
            val isActive = i == activeIndex
            val bg = if (isActive) activeBg else matchBg
            val fg = if (isActive) activeFg else matchFg
            for (span in m.spans) {
                if (shiftedFocusRow + span.rowOffset == row) {
                    val base = written * TerminalHighlighter.VALUES_PER_HIGHLIGHT
                    out[base] = span.startCol
                    out[base + 1] = span.endCol
                    out[base + 2] = bg
                    out[base + 3] = fg
                    written++
                    if (written >= max) break
                }
            }
        }
        return written
    }
}

/** Helpers for navigating OSC 133 semantic prompt marks and extracting last command output. */
object PromptNavigator {
    fun findPreviousPromptRow(buffer: TerminalBuffer, fromRowExclusive: Int): Int? {
        val minRow = -buffer.activeTranscriptRows
        var r = (fromRowExclusive - 1).coerceAtMost(buffer.screenRows - 1)
        while (r >= minRow) {
            if ((buffer.getPromptMarks(r) and TerminalBuffer.PROMPT_MARK_PROMPT_START) != 0) {
                return r
            }
            r--
        }
        return null
    }

    fun findNextPromptRow(buffer: TerminalBuffer, fromRowExclusive: Int): Int? {
        val maxRow = buffer.screenRows - 1
        var r = (fromRowExclusive + 1).coerceAtLeast(-buffer.activeTranscriptRows)
        while (r <= maxRow) {
            if ((buffer.getPromptMarks(r) and TerminalBuffer.PROMPT_MARK_PROMPT_START) != 0) {
                return r
            }
            r++
        }
        return null
    }

    /**
     * Extracts text between the most recent `OSC 133;C` (output start) and `OSC 133;D`
     * (command end) or the following prompt start, returning null if no marks exist.
     */
    fun extractLastCommandOutput(buffer: TerminalBuffer, maxRowInclusive: Int = buffer.screenRows - 1): String? {
        val minRow = -buffer.activeTranscriptRows
        val boundRow = maxRowInclusive.coerceIn(minRow, buffer.screenRows - 1)
        var outputStartRow = -1
        for (r in boundRow downTo minRow) {
            if ((buffer.getPromptMarks(r) and TerminalBuffer.PROMPT_MARK_OUTPUT_START) != 0) {
                outputStartRow = r
                break
            }
        }
        if (outputStartRow < minRow) return null

        var endRow = boundRow
        for (r in outputStartRow..boundRow) {
            val marks = buffer.getPromptMarks(r)
            if (r > outputStartRow && (marks and TerminalBuffer.PROMPT_MARK_PROMPT_START) != 0) {
                endRow = r - 1
                break
            }
            if ((marks and TerminalBuffer.PROMPT_MARK_COMMAND_END) != 0) {
                val endCol = buffer.getPromptMarkColumn(r, TerminalBuffer.PROMPT_MARK_COMMAND_END)
                endRow = if (endCol <= 0 && r > outputStartRow) r - 1 else r
                break
            }
        }
        if (endRow < outputStartRow) return null
        val text = buffer.getSelectedText(0, outputStartRow, buffer.columns - 1, endRow).trimEnd()
        return text.ifEmpty { null }
    }
}
