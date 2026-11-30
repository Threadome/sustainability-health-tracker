package com.threadome.tracker.ocr;

import java.util.List;

/**
 * THREAD-24: answer of POST /api/ocr/parse.
 *
 * @param items    the materials found, in tag order (empty if nothing could be read)
 * @param total    the percentages added up, e.g. 100.0
 * @param section  which part of the tag was used, e.g. "SHELL", or null if the tag has no parts
 * @param warnings plain-English things for the user to check, e.g. "We didn't recognise ..."
 */
public record ParseTextResponse(List<ParsedItem> items, double total, String section, List<String> warnings) {
}