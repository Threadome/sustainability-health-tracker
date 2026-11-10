# Threadome Scoring Rubric

**Ticket:** THREAD-10 (Epic THREAD-2, Materials Reference Data) · **Blocks:** THREAD-11 (fabric scores)
**Repo location:** `docs/scoring-rubric.md`
**Status:** Draft for team review (approve via PR)

This document defines exactly how each fabric in our reference table gets its two scores. Every number the app shows comes from these rules, so anyone on the team should be able to re-score a fabric from this page and get the same result (within a few points).

---

## 1. Score scale

| Rule | Decision |
|---|---|
| Range | Integers **0 to 100** |
| Direction | **Higher is better** (more sustainable / safer for skin) |
| Scores per fabric | Two independent scores: **Sustainability** and **Health** |
| Rounding | Factor points are whole numbers; totals are exact sums. Garment scores are rounded only at the final step (see section 5). |

> The ticket's acceptance criteria suggest "e.g. 1-10". The team chose 0-100 instead (decided 2026-09-29) because it gives enough resolution to tell similar fabrics apart (e.g. Viscose vs Modal vs Lyocell) and because a weighted average of percentages reads naturally as a 0-100 number.

### Rating bands (shown in the app next to every score)

| Score | Label |
|---|---|
| 80-100 | Excellent |
| 60-79 | Good |
| 40-59 | Fair |
| 20-39 | Poor |
| 0-19 | Very poor |

---

## 2. Sustainability score (0-100)

**Question it answers:** How much harm does producing, wearing and disposing of this fibre do to the environment?

Five factors, each scored **0-20**, summed to 0-100. This multi-criteria, additive structure follows Gonçalves et al. (2025), who combine environmental footprint and durability criteria into one apparel sustainability index. Our factors 1 and 2 mirror the impact areas used in the Higg Materials Sustainability Index (water, land, fossil resources, chemistry, energy).

Use the anchors below. Pick the closest description; in-between whole numbers are allowed when a fabric clearly sits between two anchors (note why in `docs/materials-notes.md`).

### S1. Raw material impact (0-20)
Water use, land use, pesticides/fertiliser, and whether the feedstock is fossil fuel.

| Points | Anchor |
|---|---|
| 20 | Recycled or waste feedstock, **or** a low-input crop that is usually rain-fed and needs few pesticides (e.g. hemp, flax/linen) |
| 15 | Certified organic crop, or wood pulp from certified sustainably managed forests (FSC/PEFC) |
| 10 | Conventional natural fibre with moderate inputs; animal fibre with moderate land/emissions impact (e.g. wool, silk) |
| 5 | Virgin fossil-fuel feedstock with low water/land use (e.g. polyester, elastane), **or** a natural fibre with very high water/pesticide or land-degradation impact (e.g. conventional cotton, cashmere) |
| 0 | Virgin fossil feedstock with especially harmful precursors or process emissions (e.g. acrylic from acrylonitrile, nylon 6,6 with N₂O release) |

### S2. Manufacturing impact (0-20)
Energy to turn raw material into fibre/yarn, and hazardous processing chemicals.

| Points | Anchor |
|---|---|
| 20 | Mainly mechanical processing, very few chemicals (e.g. mechanically recycled cotton) |
| 15 | Low-chemical natural processing (e.g. dew-retted linen/hemp) **or** a closed-loop solvent process with very high recovery (e.g. lyocell, >99% solvent recovered) |
| 10 | Moderate energy and chemical use (e.g. wool scouring, conventional cotton wet processing, modal with partial recovery) |
| 5 | Energy-intensive polymerisation from fossil inputs (e.g. polyester, nylon, elastane) |
| 0 | Hazardous solvent process with poor recovery and documented pollution (e.g. conventional viscose and "bamboo" viscose using carbon disulfide) |

### S3. Microplastic shedding (0-20)
What happens to the fibres that come off in the wash.

| Points | Anchor |
|---|---|
| 20 | Natural or cellulosic fibre: fragments that shed are biodegradable (cotton, linen, wool, viscose, lyocell...) |
| 10 | Synthetic, low shedding (smooth continuous filament; e.g. silk-like filament nylon) |
| 5 | Synthetic, typical shedding (e.g. polyester, recycled polyester, elastane) |
| 0 | Synthetic, high shedding (e.g. acrylic, fleece-type staple yarns) |

### S4. End of life (0-20)
Can it biodegrade, and can it realistically be recycled into new fibre?

| Points | Anchor |
|---|---|
| 20 | Biodegrades readily and can be mechanically recycled (untreated cotton, linen, hemp, wool) |
| 15 | Biodegradable, but finishes/processing slow it down or recycling options are limited (viscose, modal, lyocell, silk) |
| 10 | Not biodegradable but recycled textile-to-textile in established systems |
| 5 | Not biodegradable; recyclable in theory but mostly downcycled or landfilled in practice (e.g. polyester, nylon) |
| 0 | Not biodegradable and effectively unrecyclable, and contaminates the recycling of blends it is in (e.g. elastane, acrylic) |

### S5. Durability / longevity (0-20)
How long a garment typically lasts. Longer life means fewer replacements and a lower footprint per wear (WRAP, 2017; Ellen MacArthur Foundation, 2017).

| Points | Anchor |
|---|---|
| 20 | Very durable, gets better with wear (e.g. hemp, linen) |
| 15 | Durable, good abrasion resistance (e.g. cotton, polyester, nylon, wool) |
| 10 | Average; some pilling or weakening (e.g. modal, lyocell, silk) |
| 5 | Fragile: pills easily, loses shape, or is weak when wet (e.g. viscose, cashmere, acrylic) |
| 0 | Very short lifetime expected |

---

## 3. Health score (0-100)

**Question it answers:** How safe and comfortable is this fibre against the skin?

Four factors, each scored **0-25**, summed to 0-100.

### H1. Skin irritation / allergy risk (0-25)
Intrinsic irritation from the fibre itself, plus sensitisers that are *typically* associated with it.

| Points | Anchor |
|---|---|
| 25 | Smooth, hypoallergenic; irritation is rare (e.g. silk, lyocell, organic cotton) |
| 20 | Very low risk; occasional mechanical roughness (e.g. conventional cotton, linen once softened) |
| 15 | Low intrinsic risk, but typically dyed with disperse dyes, which are the most common textile contact allergens (e.g. polyester, nylon) |
| 10 | Mechanical "prickle" in coarse grades (fibres > ~30 µm), common discomfort for sensitive or eczema-prone skin (e.g. coarse wool, acrylic) |
| 5 | Documented contact-dermatitis cases linked to the fibre or chemicals inherent to it (e.g. elastane/rubber accelerators) |
| 0 | Frequent documented dermatitis |

> Note: wool is often called an "allergen", but the evidence says true wool allergy is very rare; discomfort is mainly prickle from coarse fibres, and superfine merino is well tolerated (Zallmann et al., 2017). Score wool by fibre fineness, not as an allergen.

### H2. Chemical residue risk (0-25)
Finishes, dyes, formaldehyde, catalyst or solvent residues that may remain in the finished fabric.

| Points | Anchor |
|---|---|
| 25 | Minimal processing and finishing; certified options (GOTS / OEKO-TEX) are common (e.g. organic cotton, hemp, linen) |
| 20 | Low residue risk under normal processing (e.g. silk, lyocell, wool) |
| 15 | Typical dye/finish load (e.g. conventional cotton, modal, polyester, nylon, recycled fibres of unknown origin) |
| 10 | Known residue concerns in some products: residual solvents or process chemicals, catalyst residues (e.g. viscose, bamboo viscose, elastane, acrylic) |
| 5 | Commonly given high-risk finishes (formaldehyde-based wrinkle resistance, flame retardants, PFAS water repellents) |
| 0 | Hazardous residues common and poorly controlled |

> Scoring is for the **generic** fibre. Certifications on a specific garment (OEKO-TEX Standard 100, GOTS) are a future feature, not part of the base score.

### H3. Breathability and moisture handling (0-25)
Air permeability, absorbency and wicking, which drive thermal comfort.

| Points | Anchor |
|---|---|
| 25 | Highly breathable and absorbent, dries quickly (e.g. linen, hemp, lyocell) |
| 20 | Breathable and absorbent (e.g. cotton, wool, modal, viscose) |
| 15 | Moderate (e.g. silk, alpaca, cashmere in knits) |
| 10 | Low absorbency, some wicking (e.g. nylon, acrylic) |
| 5 | Very low absorbency, traps heat and sweat against skin (e.g. polyester, elastane) |
| 0 | Effectively non-breathable (coated/laminated) |

### H4. Heat, odour and bacterial build-up (0-25)
How much odour and bacteria the fibre holds on to during wear.

| Points | Anchor |
|---|---|
| 25 | Naturally odour-resistant and thermoregulating (e.g. wool, alpaca) |
| 20 | Low odour retention (e.g. linen, hemp, lyocell, silk) |
| 15 | Moderate (e.g. cotton, viscose, modal, cashmere) |
| 10 | Holds odour noticeably (e.g. nylon, acrylic) |
| 5 | Strong odour retention, bacteria thrive (e.g. polyester, elastane) |
| 0 | Severe |

> Polyester retains noticeably more body odour than cotton or wool after wear (McQueen et al., 2007).

---

## 4. Worked examples

### Example A: Polyester (virgin)

**Sustainability**

| Factor | Points | Why |
|---|---|---|
| S1 Raw material | 5 | Virgin fossil feedstock; low water and land use |
| S2 Manufacturing | 5 | Energy-intensive polymerisation; antimony catalyst |
| S3 Microplastics | 5 | Synthetic, typical shedding in the wash |
| S4 End of life | 5 | Not biodegradable; recycled textile-to-textile in well under 1% of cases |
| S5 Durability | 15 | Strong and abrasion-resistant, though it pills |
| **Total** | **35** | **Poor** (5 + 5 + 5 + 5 + 15 = 35) |

**Health**

| Factor | Points | Why |
|---|---|---|
| H1 Irritation | 15 | Fibre itself is inert, but disperse dyes are common sensitisers |
| H2 Chemical residue | 15 | Typical dye/finish load; possible antimony residue, usually below limits |
| H3 Breathability | 5 | Very low absorbency, traps heat and sweat |
| H4 Odour/bacteria | 5 | Strong odour retention |
| **Total** | **40** | **Fair** (15 + 15 + 5 + 5 = 40) |

Reasons for the app (one plain sentence each, as THREAD-11 requires):
- *Sustainability:* "Made from oil, sheds microplastics in the wash and is rarely recycled into new clothes."
- *Health:* "Doesn't absorb sweat well, so it can feel hot and hold onto odour."

### Example B: Linen (for contrast)

| Sustainability | Pts | Health | Pts |
|---|---|---|---|
| S1 Raw material (rain-fed flax, few pesticides) | 20 | H1 Irritation (low; rough until softened) | 20 |
| S2 Manufacturing (retting; some bleaching) | 15 | H2 Chemical residue (minimal finishing) | 25 |
| S3 Microplastics (biodegradable fibres) | 20 | H3 Breathability (excellent) | 25 |
| S4 End of life (biodegradable, recyclable) | 20 | H4 Odour (low retention) | 20 |
| S5 Durability (very durable) | 20 | | |
| **Total** | **95 Excellent** | **Total** | **90 Excellent** |

### Example C: How fabric scores become a garment score

The scoring engine (THREAD-15/16) uses: **garment score = round( Σ (percentage / 100) × fabric score )**, rounding only the final value.

A tag reading **60% Polyester, 40% Linen**:
- Sustainability = 0.60 × 35 + 0.40 × 95 = 21.0 + 38.0 = **59 (Fair)**
- Health = 0.60 × 40 + 0.40 × 90 = 24.0 + 36.0 = **60 (Good)**

Because the percentages add up to 100, a larger share of a low-scoring fabric pulls the result down proportionally. This weighting by composition follows the presentation's approach of converting label text into standardised material-percentage data (Li & Walther, 2026).

---

## 5. Rules for edge cases

1. **Unknown or unmatched fabric:** use the `OTHER` entry, scored **50 / 50** (neutral midpoint) so it neither helps nor hurts, and show the note "We don't have data for this fabric yet."
2. **Recycled variants** (Recycled Cotton, Recycled Polyester) are separate entries. Usually only S1 and S2 change; S3 to S5 keep the virgin fibre's points unless there is evidence otherwise (e.g. recycled polyester still sheds microplastics, and mechanically recycled cotton has shorter fibres, so lower durability).
3. **Brand names map to generic fibres** via aliases: Tencel → Lyocell, Lycra/Spandex → Elastane, Rayon → Viscose, Polyamide → Nylon. Score the generic fibre.
4. **"Bamboo"** on a tag almost always means bamboo viscose (a regenerated, chemically processed fibre), so it is scored as viscose-type, not as a raw plant fibre (US FTC guidance on bamboo textiles).
5. **Score the typical product,** not best or worst case. Organic/certified versions get their own entry only if they are common on tags (e.g. Organic Cotton).
6. **Every score needs a source.** Each fabric in `docs/materials-notes.md` lists its factor points (S1-S5, H1-H4) and at least one source from section 7. If two teammates disagree by more than 5 points on a factor, discuss and record the reason.

---

## 6. Template for `docs/materials-notes.md` (used by THREAD-11)

```
### Polyester
S: S1 5 · S2 5 · S3 5 · S4 5 · S5 15 = 35 (Poor)
H: H1 15 · H2 15 · H3 5 · H4 5 = 40 (Fair)
Sources: Higg MSI; De Falco et al. 2019; Malinauskiene et al. 2013; McQueen et al. 2007
```

---

## 7. Sources and what each one supports

**From the Phase 1 presentation**

| # | Source | What it supports in this rubric |
|---|---|---|
| 1 | Gonçalves, A., Leite, B. R., & Silva, C. (2025). Sustainability index in apparel: A multicriteria model covering environmental footprint, social impacts, and durability. *Sustainability, 17*(17), 8004. https://doi.org/10.3390/su17178004 | The overall method: several criteria scored separately and combined into one consumer-friendly index; including **durability (S5)** as a sustainability criterion. |
| 2 | Li, K., & Walther, G. (2026). A harmonized fast-fashion garment-variant dataset for textile circularity and sustainability assessment. *Data in Brief, 67*, 113017. https://doi.org/10.1016/j.dib.2026.113017 | Standardising material names (our **aliases**, rule 5.3) and turning compositions into material-percentage data that feeds the **weighted garment score** (example C). |
| 3 | Su, M., & Wang, Z. (2024). Large scale multimodal fashion care recognition. *Multimedia Systems, 30*, 304. https://doi.org/10.1007/s00530-024-01461-2 | Not used for scoring itself. It supports the OCR input path that produces the compositions this rubric scores. |

**Additional sources (new)**

| # | Source | What it supports in this rubric |
|---|---|---|
| 4 | Cascale / Worldly. *Higg Materials Sustainability Index (MSI) Methodology* (June 2024). https://marketing-cdn.production.worldly.io/guides/reslib/Higg%20MSI%20Methodology%20JUNE%202024.pdf | The impact areas behind **S1 and S2** (water scarcity, global warming, eutrophication, fossil resource use, chemistry). Also why polyester gets credit for low water/land use even though it is fossil-based. The presentation already names Higg MSI as the reference we simplify. |
| 5 | Textile Exchange. *Materials Market Report* (annual). https://textileexchange.org/knowledge-center/reports/ | Fibre market shares, recycled polyester share, and "preferred fibre" definitions (organic, recycled, certified cellulose) used for **S1** anchors and the recycled-variant rule. |
| 6 | Shen, L., Worrell, E., & Patel, M. K. (2010). Environmental impact assessment of man-made cellulose fibres. *Resources, Conservation and Recycling, 55*(2), 260-274. https://doi.org/10.1016/j.resconrec.2010.10.001 | **S2** ranking among cellulosics: lyocell (Tencel) has lower impacts than modal and conventional viscose. |
| 7 | Changing Markets Foundation (2017). *Dirty Fashion: How pollution in the global textiles supply chain is making viscose toxic.* https://changingmarkets.org | **S2 = 0** anchor: carbon disulfide pollution and worker exposure from conventional viscose production. |
| 8 | De Falco, F., Di Pace, E., Cocca, M., & Avella, M. (2019). The contribution of washing processes of synthetic clothes to microplastic pollution. *Scientific Reports, 9*, 6633. https://doi.org/10.1038/s41598-019-43023-x | **S3:** synthetic garments release large numbers of microfibres per wash. |
| 9 | Napper, I. E., & Thompson, R. C. (2016). Release of synthetic microplastic plastic fibres from domestic washing machines: Effects of fabric type and washing conditions. *Marine Pollution Bulletin, 112*(1-2), 39-45. https://doi.org/10.1016/j.marpolbul.2016.09.025 | **S3:** acrylic shed the most fibres of the fabrics tested, so it gets the lowest anchor (0). |
| 10 | Zambrano, M. C., Pawlak, J. J., Daystar, J., Ankeny, M., Cheng, J. J., & Venditti, R. A. (2019). Microfibers generated from the laundering of cotton, rayon and polyester based fabrics and their aquatic biodegradation. *Marine Pollution Bulletin, 142*, 394-407. https://doi.org/10.1016/j.marpolbul.2019.02.062 | **S3 and S4:** cotton and rayon microfibres biodegrade in water, polyester does not. Basis for giving natural/cellulosic fibres full S3 points. |
| 11 | Ellen MacArthur Foundation (2017). *A New Textiles Economy: Redesigning fashion's future.* https://www.ellenmacarthurfoundation.org/a-new-textiles-economy | **S4:** less than 1% of clothing material is recycled into new clothing; **S5:** longer use is the biggest lever on impact. |
| 12 | WRAP (2017). *Valuing Our Clothes: The cost of UK fashion.* https://www.wrap.ngo | **S5:** extending a garment's active life cuts its carbon, water and waste footprint. |
| 13 | Zallmann, M., et al. (2017). Debunking the myth of wool allergy: Reviewing the evidence for immune and non-immune cutaneous reactions. *Acta Dermato-Venereologica, 97*(8), 906-915. https://doi.org/10.2340/00015555-2655 | **H1:** wool is not a true allergen; prickle comes from coarse fibres, and fine merino is well tolerated. |
| 14 | Malinauskiene, L., Bruze, M., Ryberg, K., Zimerson, E., & Isaksson, M. (2013). Textile dyes and contact dermatitis: Current knowledge and future perspectives. *Contact Dermatitis, 68*(2), 65-75. https://doi.org/10.1111/cod.12001 | **H1:** disperse dyes (used on polyester, nylon, acetate) are the main textile contact allergens. |
| 15 | Swedish Chemicals Agency (KemI) (2014). *Chemicals in textiles: Risks to human health and the environment* (Report 6/14). https://www.kemi.se/en/publications/reports/2014/report-6-14-chemicals-in-textiles | **H2:** which residues matter (formaldehyde, dyes, flame retardants, PFAS, antimony) and which processes leave them. |
| 16 | European Commission (2023). Commission Regulation (EU) 2023/1464 amending REACH Annex XVII as regards formaldehyde and formaldehyde releasers. https://eur-lex.europa.eu/eli/reg/2023/1464/oj | **H2 = 5** anchor: formaldehyde from finishes is a recognised, regulated consumer exposure. |
| 17 | OEKO-TEX. *STANDARD 100 by OEKO-TEX.* https://www.oeko-tex.com/en/our-standards/oeko-tex-standard-100 | **H2:** benchmark for tested-for-harmful-substances textiles; basis for the "certified options common" anchor. |
| 18 | Global Organic Textile Standard (GOTS). https://global-standard.org | **S1 = 15** (organic) and **H2 = 25** anchors: restricted chemical inputs across processing. |
| 19 | McQueen, R. H., Laing, R. M., Brooks, H. J. L., & Niven, B. E. (2007). Odor intensity in apparel fabrics and the link with bacterial populations. *Textile Research Journal, 77*(7), 449-456. https://doi.org/10.1177/0040517507074816 | **H4:** polyester retains more odour than cotton and wool. |
| 20 | Li, Y. (2001). The science of clothing comfort. *Textile Progress, 31*(1-2). | **H3:** how moisture absorption, wicking and air permeability drive thermal comfort. |
| 21 | U.S. Federal Trade Commission. *How to avoid bamboozling your customers.* https://www.ftc.gov/business-guidance/resources/how-avoid-bamboozling-your-customers | Rule 5.4: "bamboo" textiles are usually rayon/viscose and must be labelled that way. |

---

## 8. Some other important limitations to know

- Scores are **generic per fibre**. Real garments vary with farm, mill, dye house and certification; we can't see that from a tag.
- Our points are an **expert-judgement simplification** of LCA data (e.g. Higg MSI), not a full life-cycle assessment.
- Social impacts (labour conditions), which Gonçalves et al. (2025) include, are **out of scope** because they can't be inferred from fabric composition.
- Health scores describe **typical comfort and residue risk**, not medical advice. People with specific allergies should follow their doctor's guidance.
