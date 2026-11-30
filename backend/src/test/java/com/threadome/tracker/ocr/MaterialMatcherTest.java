package com.threadome.tracker.ocr;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

// THREAD-24: the small helpers behind the matching
class MaterialMatcherTest {

    @Test
    void normalize_lowercasesAndDropsAccentsAndSymbols() {
        assertThat(MaterialMatcher.normalize("  ALGODÓN!! ")).isEqualTo("algodon");
        assertThat(MaterialMatcher.normalize("Organic   Cotton")).isEqualTo("organic cotton");
        assertThat(MaterialMatcher.normalize("‘COTTON")).isEqualTo("cotton");
    }

    @Test
    void levenshtein_countsSingleLetterChanges() {
        assertThat(MaterialMatcher.levenshtein("wool", "wool")).isZero();
        assertThat(MaterialMatcher.levenshtein("woo", "wool")).isEqualTo(1);
        assertThat(MaterialMatcher.levenshtein("cottn", "cotton")).isEqualTo(1);
        assertThat(MaterialMatcher.levenshtein("viscsoe", "viscose")).isEqualTo(2);
        assertThat(MaterialMatcher.levenshtein("silk", "wool")).isEqualTo(4);
    }
}