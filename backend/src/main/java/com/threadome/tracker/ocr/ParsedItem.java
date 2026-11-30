package com.threadome.tracker.ocr;

/**
 * THREAD-24: one material found on the tag.
 *
 * @param material    the material name from our table, or "Other / Unknown" when confidence is UNKNOWN
 * @param percentage  e.g. 45.0
 * @param matchedText the words on the tag this came from, e.g. "POLYAMIDE", so the user can check it
 * @param confidence  how sure we are (see MatchConfidence)
 */
public record ParsedItem(String material, double percentage, String matchedText, MatchConfidence confidence) {
}