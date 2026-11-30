package com.threadome.tracker.ocr;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * THREAD-24: turns the messy text OCR read from a care tag into materials and percentages.
 *
 * <p>What it handles:
 * <ul>
 *   <li>"45% Cotton", "45 % cotton", "Cotton 45%" and "65%POLYESTER", several per line or one per line.</li>
 *   <li>OCR slips inside numbers: O becomes 0, I and l become 1 ("1O0%" = 100%); 0 inside words becomes O ("W00L").</li>
 *   <li>The same list in several languages ("80% WOOL / LAINE / LANA"): the first complete set that adds up to
 *       100 is used, and a material that comes up again is skipped.</li>
 *   <li>Tags with parts ("SHELL: 80% Wool 20% Nylon / LINING: 100% Polyester"): only the first part with
 *       materials is used, with a warning.</li>
 *   <li>Anything it can't match is returned as UNKNOWN with the original words and a warning, never guessed.</li>
 * </ul>
 */
@Component
public class TagTextParser {

    /** Longer than any real care tag; protects the server from huge requests. */
    public static final int MAX_TEXT_LENGTH = 10_000;

    private static final double FULL = 100.0;
    private static final double TOLERANCE = 0.01;

    // Words that start a new part of the tag. Several in a row ("SHELL / EXTERIEUR / EXTERIOR") count as one.
    private static final Pattern SECTION_HEADER = Pattern.compile(
            "\\b(outer shell|shell|outer|exterior|exterieur|main fabric|body|lining|doublure|forro|futter|fodera"
                    + "|filling|padding|wadding|rembourrage|relleno|trim|rib|contrast|pocketing)\\b\\s*:?",
            Pattern.CASE_INSENSITIVE);

    // A percentage: up to 3 digits (allowing O/I/l slips), optional decimals, then %. Not glued to a word on the left.
    private static final Pattern PERCENT = Pattern.compile("(?<![A-Za-z0-9])([0-9OoIl]{1,3}(?:[.,][0-9]{1,2})?)\\s*%");

    private static final Pattern LETTERS = Pattern.compile("[A-Za-z]");

    private final MaterialMatcher matcher;

    public TagTextParser(MaterialMatcher matcher) {
        this.matcher = matcher;
    }

    public ParseTextResponse parse(String rawText) {
        List<String> warnings = new ArrayList<>();
        if (rawText == null || rawText.isBlank()) {
            warnings.add("We couldn't find any text on this photo. Try another photo or enter the materials below.");
            return new ParseTextResponse(List.of(), 0, null, warnings);
        }
        if (rawText.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("The text is too long to be a care tag (over " + MAX_TEXT_LENGTH + " characters).");
        }

        String text = stripAccents(rawText).replace("\r\n", "\n").replace('\r', '\n');
        MaterialMatcher.Lookup lookup = matcher.lookup();

        // Read every part of the tag, then use the first one that has materials in it
        List<Section> sections = splitSections(text);
        Section used = null;
        List<String> namedWithMaterials = new ArrayList<>();
        for (Section section : sections) {
            Section parsed = parseSection(section, lookup);
            if (!parsed.items.isEmpty()) {
                if (used == null) {
                    used = parsed;
                }
                namedWithMaterials.add(section.name == null ? "the first part" : section.name);
            }
        }

        if (used == null) {
            warnings.add("We couldn't find any materials with percentages in this text. "
                    + "Try another photo or enter the materials below.");
            return new ParseTextResponse(List.of(), 0, null, warnings);
        }

        if (namedWithMaterials.size() > 1) {
            String which = used.name == null ? "the first part" : used.name;
            warnings.add("This tag has more than one part (" + String.join(", ", namedWithMaterials)
                    + "). We only used " + which + ".");
        }
        warnings.addAll(used.warnings);

        double total = Math.round(used.items.stream().mapToDouble(ParsedItem::percentage).sum() * 10) / 10.0;
        for (ParsedItem item : used.items) {
            if (item.confidence() == MatchConfidence.FUZZY) {
                warnings.add("We read \"" + item.matchedText() + "\" as " + item.material() + ". Please check it.");
            } else if (item.confidence() == MatchConfidence.UNKNOWN) {
                warnings.add("We didn't recognise \"" + item.matchedText() + "\". Please choose the right material.");
            }
        }
        if (Math.abs(total - FULL) > TOLERANCE) {
            warnings.add("The percentages add up to " + formatNumber(total)
                    + "%, not 100%. Some may be missing or misread.");
        }
        return new ParseTextResponse(List.copyOf(used.items), total, used.name, warnings);
    }

    // ---- sections ----

    private record Section(String name, String text, List<ParsedItem> items, List<String> warnings) {
        Section(String name, String text) {
            this(name, text, new ArrayList<>(), new ArrayList<>());
        }
    }

    private static List<Section> splitSections(String text) {
        List<Section> sections = new ArrayList<>();
        Matcher m = SECTION_HEADER.matcher(text);
        String currentName = null;
        int bodyStart = 0;
        while (m.find()) {
            String between = text.substring(bodyStart, m.start());
            boolean onlySeparators = !between.matches("(?s).*[A-Za-z0-9].*");
            if (onlySeparators && currentName != null) {
                bodyStart = m.end(); // "SHELL / EXTERIEUR": same header in another language
                continue;
            }
            sections.add(new Section(currentName, between));
            currentName = m.group(1).toUpperCase(Locale.ROOT);
            bodyStart = m.end();
        }
        sections.add(new Section(currentName, text.substring(bodyStart)));
        return sections;
    }

    // ---- pairs inside one section ----

    private Section parseSection(Section section, MaterialMatcher.Lookup lookup) {
        String text = section.text;
        List<int[]> spans = new ArrayList<>();   // [start, end] of each percentage
        List<Double> values = new ArrayList<>();
        Set<Integer> linesWithNumbers = new LinkedHashSet<>();
        Matcher m = PERCENT.matcher(text);
        while (m.find()) {
            Double value = readNumber(m.group(1));
            if (value == null) {
                continue;
            }
            spans.add(new int[] {m.start(), m.end()});
            values.add(value);
            linesWithNumbers.add(lineNumber(text, m.start()));
        }

        // Lines with a % we couldn't read, e.g. "as% COTTON": tell the user instead of dropping them silently
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains("%") && !linesWithNumbers.contains(i)) {
                section.warnings.add("We couldn't read the percentage in \"" + lines[i].trim() + "\".");
            }
        }
        if (spans.isEmpty()) {
            return section;
        }

        boolean nameFirst = isNameFirst(text, spans);
        Set<String> seen = new LinkedHashSet<>();
        double running = 0;
        for (int i = 0; i < spans.size(); i++) {
            double value = values.get(i);
            String candidate = nameFirst ? textBefore(text, spans, i) : textAfter(text, spans, i);
            String number = formatNumber(value) + "%";
            Double misread = percentSignReadAsNine(value);
            if (misread != null) {
                section.warnings.add("We read \"" + number + "\" as " + formatNumber(misread) + "%. Please check it.");
                value = misread;
            }
            if (value <= 0 || value > FULL) {
                section.warnings.add("We skipped \"" + number + "\" because it isn't a sensible percentage.");
                continue;
            }
            if (!LETTERS.matcher(candidate).find()) {
                section.warnings.add("We found " + number + " but couldn't read the material next to it.");
                continue;
            }
            ParsedItem item = bestMatch(candidate, value, lookup);
            if (item.confidence() == MatchConfidence.UNKNOWN && item.matchedText().replaceAll("[^A-Za-z]", "").length() < 3) {
                // One or two stray letters ("oe") are OCR noise, not a material name
                section.warnings.add("We found " + number + " but couldn't read the material next to it.");
                continue;
            }
            String key = item.confidence() == MatchConfidence.UNKNOWN
                    ? "?" + item.matchedText().toLowerCase(Locale.ROOT) : item.material();
            if (!seen.add(key)) {
                continue; // same material again, usually the same list in another language
            }
            section.items.add(item);
            running += value;
            if (Math.abs(running - FULL) <= TOLERANCE) {
                break; // a complete set; anything after is usually a translation or another part
            }
        }
        return section;
    }

    /** "Cotton 45%" style: letters before the first % on its line and nothing after the last % on its line. */
    private static boolean isNameFirst(String text, List<int[]> spans) {
        int first = spans.get(0)[0];
        String beforeFirst = text.substring(text.lastIndexOf('\n', first - 1) + 1, first);
        int last = spans.get(spans.size() - 1)[1];
        int lineEnd = text.indexOf('\n', last);
        String afterLast = text.substring(last, lineEnd < 0 ? text.length() : lineEnd);
        return LETTERS.matcher(beforeFirst).find() && !LETTERS.matcher(afterLast).find();
    }

    /** Number-first: the rest of the line after this %, up to the next %. */
    private static String textAfter(String text, List<int[]> spans, int i) {
        int start = spans.get(i)[1];
        int end = i + 1 < spans.size() ? spans.get(i + 1)[0] : text.length();
        int newline = text.indexOf('\n', start);
        if (newline >= 0 && newline < end) {
            end = newline;
        }
        return text.substring(start, end);
    }

    /** Name-first: the text on the same line between the previous % and this one. */
    private static String textBefore(String text, List<int[]> spans, int i) {
        int end = spans.get(i)[0];
        int start = i > 0 ? spans.get(i - 1)[1] : 0;
        int newline = text.lastIndexOf('\n', end - 1);
        if (newline >= start) {
            start = newline + 1;
        }
        return text.substring(start, end);
    }

    /** "WOOL / LAINE / LANA": try each language and keep the most confident match. */
    private static ParsedItem bestMatch(String candidate, double value, MaterialMatcher.Lookup lookup) {
        ParsedItem best = null;
        String firstWords = null;
        for (String part : candidate.split("[/|,;]")) {
            String words = cleanWords(part);
            if (words.isEmpty()) {
                continue;
            }
            if (firstWords == null) {
                firstWords = words;
            }
            MaterialMatcher.Match match = lookup.match(words);
            if (match.confidence() != MatchConfidence.UNKNOWN
                    && (best == null || match.confidence().ordinal() < best.confidence().ordinal())) {
                best = new ParsedItem(match.material(), value, words, match.confidence());
            }
        }
        if (best != null) {
            return best;
        }
        String shown = firstWords == null ? candidate.trim() : firstWords;
        return new ParsedItem(MaterialMatcher.UNKNOWN_MATERIAL, value, shown, MatchConfidence.UNKNOWN);
    }

    /** Keeps the words, fixing 0 inside words to O ("W00L" -> "WOOL") and dropping stray symbols. */
    private static String cleanWords(String part) {
        String fixed = part.replaceAll("(?<=[A-Za-z])0|0(?=[A-Za-z])", "O");
        fixed = fixed.replaceAll("(?<=[A-Za-z])0|0(?=[A-Za-z])", "O"); // second pass for "00"
        return fixed.replaceAll("[^A-Za-z\\- ]+", " ").replaceAll("\\s+", " ").trim();
    }

    /** "45" -> 45.0, "1O0" -> 100.0, "2,5" -> 2.5; null if there is no real digit in it. */
    private static Double readNumber(String raw) {
        if (!raw.matches(".*[0-9].*")) {
            return null;
        }
        String fixed = raw.replace('O', '0').replace('o', '0').replace('I', '1').replace('l', '1').replace(',', '.');
        try {
            return Double.parseDouble(fixed);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * OCR often reads "%" as an extra 9: "80%" comes out as "809%". A 3-digit number over 100 ending in 9
     * is almost certainly that, so we use the first two digits (and warn).
     */
    private static Double percentSignReadAsNine(double value) {
        if (value > FULL && value < 1000 && value == Math.rint(value) && ((long) value) % 10 == 9) {
            return Math.floor(value / 10);
        }
        return null;
    }

    private static int lineNumber(String text, int index) {
        int line = 0;
        for (int i = 0; i < index; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private static String formatNumber(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String stripAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}