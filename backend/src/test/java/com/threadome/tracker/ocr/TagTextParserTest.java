package com.threadome.tracker.ocr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// THREAD-24: realistic OCR output, against the real materials table (Flyway seed data).
// Several strings are exactly what Tesseract.js, PaddleOCR and docTR read from the sample photos in THREAD-22.
@SpringBootTest
class TagTextParserTest {

    @Autowired
    private TagTextParser parser;

    @Test
    void ticketExample_fiveMaterialsAddingUpTo100() {
        ParseTextResponse r = parser.parse("45% COTTON 20% WOOL 15% VISCOSE 15% CASHMERE 5% ELASTANE");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage, ParsedItem::confidence)
                .containsExactly(
                        tuple("Cotton", 45.0, MatchConfidence.EXACT),
                        tuple("Wool", 20.0, MatchConfidence.EXACT),
                        tuple("Viscose", 15.0, MatchConfidence.EXACT),
                        tuple("Cashmere", 15.0, MatchConfidence.EXACT),
                        tuple("Elastane", 5.0, MatchConfidence.EXACT));
        assertThat(r.total()).isEqualTo(100.0);
        assertThat(r.warnings()).isEmpty();
    }

    @Test
    void polyamideMapsToNylonByAlias() {
        ParseTextResponse r = parser.parse("80% Wool 20% Polyamide");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::matchedText, ParsedItem::confidence)
                .containsExactly(
                        tuple("Wool", "Wool", MatchConfidence.EXACT),
                        tuple("Nylon", "Polyamide", MatchConfidence.ALIAS));
        assertThat(r.total()).isEqualTo(100.0);
    }

    @Test
    void cleanPhoto_onePerLine_ignoresTheOtherLines() {
        // Tesseract.js on docs/ocr-samples/tag1-easy.jpg
        ParseTextResponse r = parser.parse("65% POLYESTER\n35% COTTON\nMADE IN BANGLADESH\nRN 54867 CA 23459\nHMAARAG®D\n");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage)
                .containsExactly(tuple("Polyester", 65.0), tuple("Cotton", 35.0));
        assertThat(r.warnings()).isEmpty();
    }

    @Test
    void noSpaces_paddleOcrStyle() {
        // PaddleOCR on tag1-easy.jpg drops the spaces
        ParseTextResponse r = parser.parse("65%POLYESTER\n35%COTTON\nMADEINBANGLADESH\nRN54867CA23459");

        assertThat(r.items()).extracting(ParsedItem::material).containsExactly("Polyester", "Cotton");
    }

    @Test
    void multiLanguage_shellAndLining_usesShellAndWarns() {
        // Tesseract.js (with contrast step) on docs/ocr-samples/tag2-medium.jpg: "Woo" misread, "LAINE" rescues it
        String text = """
                SHELL / EXTERIEUR / EXTERIOR
                80% Woo / LAINE ; LANA
                20% POLYAMIDE NYLON

                LINING / DOUBLURE ! FORRO

                100% VISCOsE
                DRY CLEAN ONLY
                NETTOYAGE A SEC
                MADE in PORTUGAL
                """;

        ParseTextResponse r = parser.parse(text);

        assertThat(r.section()).isEqualTo("SHELL");
        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage, ParsedItem::confidence)
                .containsExactly(
                        tuple("Wool", 80.0, MatchConfidence.ALIAS),
                        tuple("Nylon", 20.0, MatchConfidence.EXACT));
        assertThat(r.total()).isEqualTo(100.0);
        assertThat(r.warnings()).containsExactly("This tag has more than one part (SHELL, LINING). We only used SHELL.");
    }

    @Test
    void shellAndLiningOnOneLine() {
        ParseTextResponse r = parser.parse("SHELL: 80% Wool 20% Nylon / LINING: 100% Polyester");

        assertThat(r.section()).isEqualTo("SHELL");
        assertThat(r.items()).extracting(ParsedItem::material).containsExactly("Wool", "Nylon");
        assertThat(r.warnings()).anyMatch(w -> w.contains("We only used SHELL"));
    }

    @Test
    void sameListRepeatedInLanguages_stopsAfterFirstFullSet() {
        String text = "100% COTTON / COTON / ALGODON\n100% BAUMWOLLE\n60% COTON 40% POLYESTER";

        ParseTextResponse r = parser.parse(text);

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage)
                .containsExactly(tuple("Cotton", 100.0));
        assertThat(r.warnings()).isEmpty();
    }

    @Test
    void foreignNamesOnly_matchByAlias() {
        ParseTextResponse r = parser.parse("70% ALGODÓN 25% POLIÉSTER 5% ELASTANO");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::confidence)
                .containsExactly(
                        tuple("Cotton", MatchConfidence.ALIAS),
                        tuple("Polyester", MatchConfidence.ALIAS),
                        tuple("Elastane", MatchConfidence.ALIAS));
    }

    @Test
    void nameBeforeNumber_withSpaceBeforePercent() {
        ParseTextResponse r = parser.parse("Cotton 95 %\nSpandex 5 %");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage, ParsedItem::confidence)
                .containsExactly(
                        tuple("Cotton", 95.0, MatchConfidence.EXACT),
                        tuple("Elastane", 5.0, MatchConfidence.ALIAS));
    }

    @Test
    void ocrSlipsInNumbersAndWords_areFixed() {
        // "1O0%" = 100% (letter O), "W00L" = WOOL (zeros), "5O%" = 50%
        assertThat(parser.parse("1O0% COTTON").items()).extracting(ParsedItem::percentage).containsExactly(100.0);

        ParseTextResponse r = parser.parse("5O% W00L 5O% LINEN");
        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage)
                .containsExactly(tuple("Wool", 50.0), tuple("Linen", 50.0));
    }

    @Test
    void closeSpelling_isFuzzyAndFlagged() {
        ParseTextResponse r = parser.parse("60% COTTN 40% POLYESTR");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::confidence)
                .containsExactly(tuple("Cotton", MatchConfidence.FUZZY), tuple("Polyester", MatchConfidence.FUZZY));
        assertThat(r.warnings()).contains(
                "We read \"COTTN\" as Cotton. Please check it.",
                "We read \"POLYESTR\" as Polyester. Please check it.");
    }

    @Test
    void unknownMaterial_isFlaggedNotGuessed() {
        ParseTextResponse r = parser.parse("90% QIVIUT 10% SILK");

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::matchedText, ParsedItem::confidence)
                .containsExactly(
                        tuple("Other / Unknown", "QIVIUT", MatchConfidence.UNKNOWN),
                        tuple("Silk", "SILK", MatchConfidence.EXACT));
        assertThat(r.warnings()).containsExactly("We didn't recognise \"QIVIUT\". Please choose the right material.");
    }

    @Test
    void halfReadTag_warnsAboutTheMissingLineAndTheTotal() {
        // Tesseract.js on the cropped hard sample: "45%" came out as "as%"
        String text = """
                RAINS CY LAK ¢
                J as% ‘COTTON
                20% WOOL
                © 15% VISCOSE
                © 15% CASHMERE
                § 00 5% ELASTANE
                $95 MADE IN CHINA
                """;

        ParseTextResponse r = parser.parse(text);

        assertThat(r.items()).extracting(ParsedItem::material)
                .containsExactly("Wool", "Viscose", "Cashmere", "Elastane");
        assertThat(r.total()).isEqualTo(55.0);
        assertThat(r.warnings()).containsExactly(
                "We couldn't read the percentage in \"J as% ‘COTTON\".",
                "The percentages add up to 55%, not 100%. Some may be missing or misread.");
    }

    @Test
    void garbledText_givesNothingAndAWarning() {
        // Tesseract.js on the uncropped hard sample
        String text = "Risse\ni :\nas corto\"\n5 qe wot\n= iy y15¢e0 .\nge = CASHME €\n) = gLAST AN\n% NA\n0 Re MADE pL cot";

        ParseTextResponse r = parser.parse(text);

        assertThat(r.items()).isEmpty();
        assertThat(r.total()).isZero();
        assertThat(r.warnings()).last().asString().startsWith("We couldn't find any materials with percentages");
    }

    @Test
    void emptyOrMissingText_givesAWarningNotAnError() {
        assertThat(parser.parse("").warnings()).containsExactly(
                "We couldn't find any text on this photo. Try another photo or enter the materials below.");
        assertThat(parser.parse(null).items()).isEmpty();
    }

    @Test
    void decimalPercentages() {
        ParseTextResponse r = parser.parse("97,5% COTTON 2,5% ELASTANE");

        assertThat(r.items()).extracting(ParsedItem::percentage).containsExactly(97.5, 2.5);
        assertThat(r.total()).isEqualTo(100.0);
    }

    @Test
    void twoWordMaterialNames() {
        ParseTextResponse r = parser.parse("60% ORGANIC COTTON 40% RECYCLED POLYESTER");

        assertThat(r.items()).extracting(ParsedItem::material)
                .containsExactly("Organic Cotton", "Recycled Polyester");
    }

    @Test
    void numberWithoutMaterial_isReported() {
        ParseTextResponse r = parser.parse("60% COTTON\n40%\nRN 12345");

        assertThat(r.items()).extracting(ParsedItem::material).containsExactly("Cotton");
        assertThat(r.warnings()).containsExactly(
                "We found 40% but couldn't read the material next to it.",
                "The percentages add up to 60%, not 100%. Some may be missing or misread.");
    }

    @Test
    void hugeText_isRejected() {
        assertThatThrownBy(() -> parser.parse("x".repeat(TagTextParser.MAX_TEXT_LENGTH + 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void percentSignReadAsNine_isFixedAndFlagged() {
        // Tesseract.js in the browser on docs/ocr-samples/tag2-medium.jpg read "80%" as "809%"
        String text = """
                SHELL / EXTERIEUR / EXTERIOR
                809% Wooy / LAINE ; LANA
                20% POLYAMIDE NYLON

                LINING / DOUBLURE ! FORRO

                100% VISCOSsE
                """;

        ParseTextResponse r = parser.parse(text);

        assertThat(r.items()).extracting(ParsedItem::material, ParsedItem::percentage)
                .containsExactly(tuple("Wool", 80.0), tuple("Nylon", 20.0));
        assertThat(r.total()).isEqualTo(100.0);
        assertThat(r.warnings()).contains("We read \"809%\" as 80%. Please check it.");
    }

    @Test
    void oneOrTwoStrayLetters_areNotReportedAsAMaterial() {
        // Tesseract.js in the browser on the uncropped hard sample
        ParseTextResponse r = parser.parse("as corto\"\ni i 20% ¥ oe\ngen VISE ee");

        assertThat(r.items()).isEmpty();
        assertThat(r.warnings()).last().asString().startsWith("We couldn't find any materials");
    }

    @Test
    void shortAliasStillWorks() {
        // EU tags often use codes: PA = polyamide (Nylon)
        ParseTextResponse r = parser.parse("100% PA");

        assertThat(r.items()).extracting(ParsedItem::material).containsExactly("Nylon");
    }
}