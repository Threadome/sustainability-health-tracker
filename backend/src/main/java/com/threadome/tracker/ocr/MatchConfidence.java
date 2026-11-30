package com.threadome.tracker.ocr;

/**
 * THREAD-24: how sure we are that the text on the tag means this material.
 * EXACT = same as a material name, ALIAS = another name for it (e.g. Polyamide = Nylon),
 * FUZZY = close spelling, probably an OCR slip (e.g. "WOO" = Wool), UNKNOWN = no idea, so we don't guess.
 */
public enum MatchConfidence {
    EXACT, ALIAS, FUZZY, UNKNOWN
}