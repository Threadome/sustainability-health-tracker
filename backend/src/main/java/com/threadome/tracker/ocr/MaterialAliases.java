package com.threadome.tracker.ocr;

import java.util.Map;

/**
 * THREAD-24: other names for the fabrics in our materials table, so tag text can be matched.
 * Keys are lower case without accents (see MaterialMatcher.normalize); values are material names
 * exactly as in the materials table.
 *
 * <p>Kept in code rather than a new database table so this ticket doesn't add a Flyway migration
 * that could clash with Sprint 3 work. It can move into the database later.
 */
final class MaterialAliases {

    private MaterialAliases() {}

    static final Map<String, String> ALIASES = Map.ofEntries(
            // Nylon
            Map.entry("polyamide", "Nylon"),
            Map.entry("polyamid", "Nylon"),
            Map.entry("poliamida", "Nylon"),
            Map.entry("poliammide", "Nylon"),
            Map.entry("pa", "Nylon"),
            // Elastane
            Map.entry("spandex", "Elastane"),
            Map.entry("lycra", "Elastane"),
            Map.entry("elasthanne", "Elastane"),
            Map.entry("elastan", "Elastane"),
            Map.entry("elastano", "Elastane"),
            Map.entry("elastam", "Elastane"),
            // Cotton
            Map.entry("coton", "Cotton"),
            Map.entry("algodon", "Cotton"),
            Map.entry("cotone", "Cotton"),
            Map.entry("baumwolle", "Cotton"),
            Map.entry("algodao", "Cotton"),
            Map.entry("organic cotton", "Organic Cotton"),
            Map.entry("coton biologique", "Organic Cotton"),
            Map.entry("algodon organico", "Organic Cotton"),
            Map.entry("recycled cotton", "Recycled Cotton"),
            // Polyester
            Map.entry("poliester", "Polyester"),
            Map.entry("poliestere", "Polyester"),
            Map.entry("pes", "Polyester"),
            Map.entry("recycled polyester", "Recycled Polyester"),
            Map.entry("polyester recycle", "Recycled Polyester"),
            Map.entry("poliester reciclado", "Recycled Polyester"),
            // Wool
            Map.entry("laine", "Wool"),
            Map.entry("lana", "Wool"),
            Map.entry("wolle", "Wool"),
            Map.entry("merino", "Wool"),
            Map.entry("merino wool", "Wool"),
            // Linen
            Map.entry("lin", "Linen"),
            Map.entry("lino", "Linen"),
            Map.entry("leinen", "Linen"),
            Map.entry("flax", "Linen"),
            // Hemp
            Map.entry("chanvre", "Hemp"),
            Map.entry("canamo", "Hemp"),
            Map.entry("hanf", "Hemp"),
            Map.entry("canapa", "Hemp"),
            // Silk
            Map.entry("soie", "Silk"),
            Map.entry("seda", "Silk"),
            Map.entry("seta", "Silk"),
            Map.entry("seide", "Silk"),
            // Viscose
            Map.entry("rayon", "Viscose"),
            Map.entry("viscosa", "Viscose"),
            Map.entry("viskose", "Viscose"),
            // Bamboo
            Map.entry("bambou", "Bamboo"),
            Map.entry("bambu", "Bamboo"),
            Map.entry("bamboo viscose", "Bamboo"),
            // Lyocell
            Map.entry("tencel", "Lyocell"),
            // Acrylic
            Map.entry("acrylique", "Acrylic"),
            Map.entry("acrilico", "Acrylic"),
            Map.entry("polyacrylic", "Acrylic"),
            Map.entry("polyacryl", "Acrylic"),
            // Cashmere
            Map.entry("cachemire", "Cashmere"),
            Map.entry("cachemira", "Cashmere"),
            Map.entry("kaschmir", "Cashmere"),
            Map.entry("cashmere wool", "Cashmere"));
}