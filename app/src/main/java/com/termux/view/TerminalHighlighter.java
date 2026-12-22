package com.termux.view;

import androidx.annotation.NonNull;

import com.termux.terminal.TerminalEmulator;

/**
 * Provides sorted, non-overlapping per-row color highlights (e.g. search matches) drawn by
 * {@link TerminalRenderer} without mutating terminal cell styles.
 */
public interface TerminalHighlighter {

    /** Four ints per highlight: startCol (incl), endCol (excl), bgColor, fgColor. */
    int VALUES_PER_HIGHLIGHT = 4;

    /** Maximum highlight spans rendered per row. */
    int MAX_HIGHLIGHTS_PER_ROW = 64;

    boolean onPrepareRender(@NonNull TerminalEmulator emulator);

    int getHighlights(@NonNull TerminalEmulator emulator, int row, @NonNull int[] out);
}
