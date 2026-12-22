package com.termux.lite

import com.termux.terminal.TerminalBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalFeaturesTest {

    private fun writeRow(buf: TerminalBuffer, row: Int, text: String, wrapped: Boolean = false) {
        var col = 0
        var i = 0
        while (i < text.length && col < buf.columns) {
            val cp = text.codePointAt(i)
            val w = com.termux.terminal.WcWidth.width(cp)
            buf.setChar(col, row, cp, 0L)
            col += if (w > 0) w else 0
            i += Character.charCount(cp)
        }
        if (wrapped) buf.setLineWrap(row)
    }

    @Test
    fun `searchBuffer finds wrapped lines and wide characters accurately`() {
        val buf = TerminalBuffer(6, 20, 4)
        writeRow(buf, 0, "hello ", wrapped = true)
        writeRow(buf, 1, "world!")
        writeRow(buf, 2, "中ab   ")

        val wrappedRes = TerminalSearchEngine.searchBuffer(buf, SearchQuery("lo wo"))
        assertNull(wrappedRes.error)
        assertEquals(1, wrappedRes.matches.size)
        val spans = wrappedRes.matches[0].spans
        assertEquals(2, spans.size)
        assertEquals(SearchHighlightSpan(rowOffset = 0, startCol = 3, endCol = 6), spans[0])
        assertEquals(SearchHighlightSpan(rowOffset = 1, startCol = 0, endCol = 2), spans[1])

        // Case sensitive vs insensitive:
        assertEquals(0, TerminalSearchEngine.searchBuffer(buf, SearchQuery("HELLO", matchCase = true)).matches.size)
        assertEquals(1, TerminalSearchEngine.searchBuffer(buf, SearchQuery("HELLO", matchCase = false)).matches.size)

        // Wide char column span covers 2 cells [0, 2):
        val wideRes = TerminalSearchEngine.searchBuffer(buf, SearchQuery("中a"))
        assertEquals(1, wideRes.matches.size)
        assertEquals(SearchHighlightSpan(rowOffset = 0, startCol = 0, endCol = 3), wideRes.matches[0].spans[0])

        // Invalid regex reports error safely without throwing:
        val invalid = TerminalSearchEngine.searchBuffer(buf, SearchQuery("[unclosed", regex = true))
        assertNotNull(invalid.error)
        assertTrue(invalid.matches.isEmpty())
    }

    @Test
    fun `PromptNavigator jumps between marks and extracts last command output`() {
        val buf = TerminalBuffer(20, 20, 6)
        writeRow(buf, 0, "$ echo hi")
        buf.setPromptMark(0, 0, TerminalBuffer.PROMPT_MARK_PROMPT_START)
        buf.setPromptMark(0, 2, TerminalBuffer.PROMPT_MARK_COMMAND_START)
        writeRow(buf, 1, "hi line 1")
        buf.setPromptMark(1, 0, TerminalBuffer.PROMPT_MARK_OUTPUT_START)
        writeRow(buf, 2, "hi line 2")
        writeRow(buf, 3, "$ ")
        buf.setPromptMark(3, 0, TerminalBuffer.PROMPT_MARK_COMMAND_END)
        buf.setPromptMark(3, 0, TerminalBuffer.PROMPT_MARK_PROMPT_START)

        assertEquals(0, PromptNavigator.findPreviousPromptRow(buf, 3))
        assertEquals(3, PromptNavigator.findNextPromptRow(buf, 0))
        assertNull(PromptNavigator.findPreviousPromptRow(buf, 0))

        val out = PromptNavigator.extractLastCommandOutput(buf, 3)
        assertEquals("hi line 1\nhi line 2", out)
    }

    @Test
    fun `sanitizeNotificationText strips escapes and collapses whitespace`() {
        val dirty = "\u001b[31mDone!\n\tLine 2\u0007\u0085end"
        assertEquals("Done! Line 2end", TermuxLiteService.sanitizeNotificationText(dirty, 100))
        assertEquals("Done!", TermuxLiteService.sanitizeNotificationText(dirty, 5))
        assertEquals("", TermuxLiteService.sanitizeNotificationText(null, 50))
    }
}
