package com.threadome.tracker.ocr;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.threadome.tracker.material.Material;
import com.threadome.tracker.material.MaterialRepository;

/**
 * THREAD-24: decides which material in our table a bit of tag text means.
 *
 * <p>Tries, in order: the exact material name, an alias (MaterialAliases), then a close spelling
 * (Levenshtein distance at most 1 for short words, 2 for longer ones). If nothing fits it says
 * UNKNOWN rather than guessing. Extra words are allowed ("COTTON RIB" still finds Cotton).
 */
@Component
public class MaterialMatcher {

    /** Name of the fallback row in the materials table. Never matched directly. */
    public static final String UNKNOWN_MATERIAL = "Other / Unknown";

    private static final int MAX_WORDS = 4;

    private final MaterialRepository repository;

    public MaterialMatcher(MaterialRepository repository) {
        this.repository = repository;
    }

    public record Match(String material, MatchConfidence confidence) {
        static final Match NONE = new Match(UNKNOWN_MATERIAL, MatchConfidence.UNKNOWN);
    }

    /** Loads the table once per tag (it's small), so one parse uses one consistent list. */
    public Lookup lookup() {
        Map<String, String> names = new LinkedHashMap<>();
        for (Material m : repository.findAll()) {
            if (!m.getName().equalsIgnoreCase(UNKNOWN_MATERIAL)) {
                names.put(normalize(m.getName()), m.getName());
            }
        }
        Map<String, String> aliases = new LinkedHashMap<>();
        MaterialAliases.ALIASES.forEach((alias, target) -> {
            if (names.containsValue(target)) {
                aliases.put(alias, target);
            }
        });
        return new Lookup(names, aliases);
    }

    /** Matching against one snapshot of the materials table. */
    public static final class Lookup {
        private final Map<String, String> names;   // normalized name -> material name
        private final Map<String, String> aliases; // normalized alias -> material name

        Lookup(Map<String, String> names, Map<String, String> aliases) {
            this.names = names;
            this.aliases = aliases;
        }

        public Match match(String text) {
            List<String> words = List.of(normalize(text).split(" "));
            if (words.isEmpty() || words.get(0).isEmpty()) {
                return Match.NONE;
            }
            words = words.subList(0, Math.min(words.size(), MAX_WORDS));
            List<String> phrases = phrasesLongestFirst(words);

            for (String phrase : phrases) {
                if (names.containsKey(phrase)) {
                    return new Match(names.get(phrase), MatchConfidence.EXACT);
                }
            }
            for (String phrase : phrases) {
                if (aliases.containsKey(phrase)) {
                    return new Match(aliases.get(phrase), MatchConfidence.ALIAS);
                }
            }
            String best = null;
            int bestDistance = Integer.MAX_VALUE;
            for (String phrase : phrases) {
                if (phrase.length() < 3) {
                    continue; // too short to guess from
                }
                int allowed = phrase.length() <= 4 ? 1 : 2;
                for (Map<String, String> table : List.of(names, aliases)) {
                    for (Map.Entry<String, String> e : table.entrySet()) {
                        if (e.getKey().length() < 3) {
                            continue;
                        }
                        int d = levenshtein(phrase, e.getKey());
                        if (d <= allowed && d < bestDistance) {
                            bestDistance = d;
                            best = e.getValue();
                        }
                    }
                }
            }
            return best == null ? Match.NONE : new Match(best, MatchConfidence.FUZZY);
        }
    }

    /** "Organic Cotton!" -> "organic cotton": lower case, no accents, letters and single spaces only. */
    static String normalize(String text) {
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z]+", " ")
                .trim();
    }

    /** All runs of neighbouring words, longest first: [a b c] -> "a b c", "a b", "b c", "a", "b", "c". */
    private static List<String> phrasesLongestFirst(List<String> words) {
        List<String> out = new ArrayList<>();
        for (int len = words.size(); len >= 1; len--) {
            for (int start = 0; start + len <= words.size(); start++) {
                out.add(String.join(" ", words.subList(start, start + len)));
            }
        }
        return out;
    }

    static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }
}