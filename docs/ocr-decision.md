# OCR decision: which tool reads the care tag photos

Jira: THREAD-22 (Epic THREAD-5, OCR Tag Scanning). Unblocks THREAD-23 (upload a photo) and THREAD-24 (parse the text).

## Decision

**We use [Tesseract.js](https://github.com/naptha/tesseract.js), running in the browser.**

In plain words: it's a free npm package. THREAD-24 runs `npm install tesseract.js` in `frontend/` and calls one function on the photo. There is no server to run, no account, no API key and no bill, and the photo never leaves the user's computer.

Two things come with this choice, because the tests below showed Tesseract.js is the weakest reader of the five on bad photos:

1. **Clean the photo up before reading it.** Greyscale and boost the contrast on a canvas first (already planned in the epic). And let the user **crop and straighten** the photo (or at least tell them to fill the frame and hold the phone straight). On our hardest tag this took Tesseract.js from 0 of 5 materials to 4 of 5.
2. **The user always checks the result.** OCR only pre-fills the normal entry form, and the user fixes anything wrong before scoring. Manual entry keeps working if OCR fails. THREAD-24's parser should also forgive small slips (`WOO` → Wool, `W00L` → Wool) by fuzzy-matching against our materials and aliases.

**When we would change our minds:** if real tag photos still come out badly *after* cropping, we switch to PaddleOCR (the most accurate free option we tested) behind a small backend endpoint. See [Plan B](#plan-b-if-tesseractjs-is-not-good-enough).

## What we compared

We looked at five options. The three free, open-source ones were **actually run** on the three sample photos. The two cloud services were compared on cost and setup from their official pricing pages but **not run**, because both need a paid cloud account with a credit card attached (see [why the cloud ones weren't run](#why-the-cloud-services-werent-run)).

| Option | What it is | Runs where |
|---|---|---|
| **Tesseract.js** (v7) | The classic open-source OCR engine, compiled to run in JavaScript | In the browser |
| **PaddleOCR** (tested through RapidOCR, its ONNX version) | Baidu's open-source deep-learning OCR | A Python program on a server |
| **docTR** (tested through OnnxTR, its ONNX version) | Mindee's open-source deep-learning OCR | A Python program on a server |
| **Google Cloud Vision** | Google's paid OCR API | Google's servers, called from our backend |
| **AWS Textract** | Amazon's paid document OCR API | Amazon's servers, called from our backend |

## The three sample tag photos

We don't have real tag photos yet, so these were generated to look like phone photos of real tags, from easy to hard. They're in [`docs/ocr-samples/`](ocr-samples/).

| Photo | What makes it hard | What the tag says (the materials we check for) |
|---|---|---|
| [`tag1-easy.jpg`](ocr-samples/tag1-easy.jpg) | Nearly nothing: big bold print, almost straight, slight blur and shadow | 65% Polyester, 35% Cotton |
| [`tag2-medium.jpg`](ocr-samples/tag2-medium.jpg) | Smaller thin print, tilted 7°, wrinkled satin, English/French/Spanish, a shell **and** a lining | Shell 80% Wool, 20% Polyamide · Lining 100% Viscose |
| [`tag3-hard.jpg`](ocr-samples/tag3-hard.jpg) | Woven label (grey on grey), tilted 13°, small in the frame, shadow, motion blur, low-quality JPEG | 45% Cotton, 20% Wool, 15% Viscose, 15% Cashmere, 5% Elastane |

**How we scored it:** for each photo we ran the OCR text through a simple pattern (`number % WORD`, with `O` → `0` fixed inside numbers) and counted how many "percentage + material" pairs came out exactly right. 10 pairs in total. This is strict on purpose: a fuzzy parser (THREAD-24) would rescue a few near misses, noted below.

## Results: accuracy

| Option | Easy (of 2) | Medium (of 3) | Hard (of 5) | **Total (of 10)** | Time per photo* |
|---|---|---|---|---|---|
| Tesseract.js, photo as is | 2 | 1 | 0 | **3** | 0.2–0.4 s |
| Tesseract.js + greyscale and contrast | 2 | 2 | 0 | **4** | 0.2–0.4 s |
| Tesseract.js + greyscale, contrast **and crop/straighten** | 2 | 2 | 4 | **8** | 0.2–0.4 s |
| PaddleOCR | 2 | 3 | 4 | **9** | 0.2–0.4 s |
| docTR | 2 | 3 | 5 | **10** | 0.8–1.7 s |
| Google Cloud Vision | not run | not run | not run | — | — |
| AWS Textract | not run | not run | not run | — | — |

\*Measured on a 4-core cloud computer in Node/Python. In a browser expect Tesseract.js to take a few seconds the first time, because it downloads its engine (about 3 MB) and English language file (about 3 MB), which the browser then caches. That last part is an estimate, not measured.

What went wrong, in short:

- **Tesseract.js** read the easy tag perfectly. On the medium tag it read `80% Woo` (the fuzzy parser would fix that) and, without the contrast step, mangled the first lines. On the hard tag, as photographed, it produced gibberish (`as corto"`, `= gLAST AN`). Once the tag was cropped and straightened it read 4 of 5, missing only `45%`, which it read as `as%`. ([cropped version](ocr-samples/tag3-hard-cropped.jpg))
- **PaddleOCR** read everything, including the tilted hard tag, without any clean-up. Its one slip was `20% W00L` (zeros instead of O's), which the fuzzy parser would fix. It drops the spaces between words (`MADEINBANGLADESH`), which doesn't matter for `65%POLYESTER`-style lines.
- **docTR** got all 10. It is the slowest and its models are the biggest download (over 100 MB), and it wrote `MADE NI CHINA`, which doesn't matter for us.

The full raw output of every run is in the [appendix](#appendix-raw-ocr-output).

## Results: cost

| Option | Cost for us | Cost if lots of people used it |
|---|---|---|
| Tesseract.js | Free (Apache 2.0 licence) | Free. Runs on each user's own device, so it costs us nothing to scale |
| PaddleOCR | Free (Apache 2.0) | Free software, but we'd pay to host a server that runs it |
| docTR | Free (Apache 2.0) | Same as PaddleOCR, and it needs a bigger server |
| Google Cloud Vision | First 1,000 photos a month free, then $1.50 per 1,000 | $1.50 per 1,000 photos (cheaper above 5 million a month). Needs a billing account with a card even for the free part |
| AWS Textract (Detect Document Text) | 1,000 pages a month free, **for the first 3 months only** (new AWS accounts) | $1.50 per 1,000 pages (US price, cheaper above 1 million). Needs an AWS account with a card |

Prices are from the official pricing pages as of November 2026 ([Google](https://cloud.google.com/vision/pricing), [AWS](https://aws.amazon.com/textract/pricing/)). For a class project the cloud bills would almost certainly stay at $0, but a forgotten key or a test loop can still cost money, and the card has to be on file.

## Results: setup effort

| Option | What we'd have to build | Effort |
|---|---|---|
| **Tesseract.js** | `npm install tesseract.js` and about 10 lines in the frontend. No backend change. THREAD-23's upload endpoint isn't needed (the epic already marks it "only if cloud OCR is chosen") | **Low** |
| PaddleOCR | A third program in the project (a small Python web service), a new upload endpoint in Spring Boot that forwards the photo to it, and instructions for everyone to install Python. CI would need it too | High |
| docTR | Same as PaddleOCR, with bigger downloads and slower runs | High |
| Google Cloud Vision | Google Cloud project, turn on billing, create a key, keep the key secret on the backend (never in the frontend), add the Google Java library, build the upload endpoint. Every teammate needs access to the key to run the app | Medium |
| AWS Textract | AWS account, IAM user and access keys, AWS Java SDK, upload endpoint, same key-sharing problem | Medium–High |

## Why Tesseract.js wins

- **Setup is the big difference.** It's the only option that is "just import a package". Everything else adds a server, a secret key, or both, to a project where two people already run a Spring Boot backend and a React frontend.
- **Cost is zero, forever**, with no card on file.
- **Privacy:** the photo stays in the user's browser.
- **The accuracy gap is real but mostly closable.** Tesseract.js scored 8/10 once photos were cleaned up and cropped, versus 9/10 and 10/10 for the deep-learning tools. And because the user always checks the pre-filled form, a missed line costs them a few seconds of typing, not a wrong score.
- **OCR is a bonus feature** (Epic 5). The simplest thing that works well enough is the right call; we keep the more accurate tools as a known Plan B.

The cloud services are probably as good as or better than PaddleOCR on real photos, but they cost the most setup effort for the least benefit here, so it wasn't worth adding cloud accounts just to test them.

## Plan B if Tesseract.js is not good enough

If real tag photos keep failing after crop and contrast (say fewer than 2 out of 3 read correctly), switch to **PaddleOCR**:

- Run it as a small Python service (RapidOCR, `pip install rapidocr_onnxruntime`, models included) next to the backend.
- THREAD-23 adds `POST /api/ocr` in Spring Boot, which forwards the photo to it and returns the text.
- THREAD-24's parser doesn't change: it still gets plain text.

Google Cloud Vision would be Plan C, only if we can't host a Python service.

## Why the cloud services weren't run

Both need a cloud account with billing turned on and a card attached before you can make a single request, and the API keys then have to be shared with every teammate and kept out of the frontend. We decided on cost and setup grounds that we wouldn't use them for this project, so running them wouldn't change the decision. If a marker asks for it, the test is easy to add later: send the same three photos and score them the same way.

## Next steps

- **Test with real tags:** take 3 photos of real care tags (one easy, one with several languages, one woven or worn), run them through Tesseract.js, and add the results here. If they fail even after cropping, use Plan B.
- **THREAD-23:** photo upload in the frontend only (JPG/PNG), no backend endpoint. Add a simple crop/rotate step, or at least clear photo tips.
- **THREAD-24:** `npm install tesseract.js`, greyscale + contrast on a canvas, `recognize()`, then parse `NN% MATERIAL` lines with fuzzy matching against materials and aliases, and flag anything it can't match.

## Appendix: raw OCR output

Exactly what each tool returned.

### Tesseract.js, photo as is

**tag1-easy**
```text
65% POLYESTER
35% COTTON
MADE IN BANGLADESH
RN 54867 CA 23459
HMAARAG®D
```

**tag2-medium**
```text
| SHELL, EXTERIEYR EXTERIOR
Loi 20% POLYAMIDE / NYLon
LINING / DOUBLURE FORRO
- 100% visc ogg
ny CLEAN ony
NETTOYAGE A SEC
MADE in PORTUGAL
```

**tag3-hard**
```text
Risse
i :
as corto"
5 qe wot
= iy y15¢e0 .
ge = CASHME €
) = gLAST AN
% NA
0 Re MADE pL cot
(… more noise)
```

### Tesseract.js + greyscale and contrast

**tag1-easy**: same as above, all lines correct.

**tag2-medium**
```text
SHELL / EXTERIEUR / EXTERIOR
80% Woo / LAINE ; LANA
20% POLYAMIDE NYLON
LINING / DOUBLURE ! FORRO
100% VISCOsE
DRY CLEAN ONLY
NETTOYAGE A SEC
MADE in PORTUGAL
```

**tag3-hard**: still noise (`Fas co`, `ds , 3 20% ¥ Cost`, `BE gs VIS gRE`, …).

**tag3-hard, cropped and straightened**
```text
RAINS CY LAK ¢
J as% ‘COTTON
20% WOOL
© 15% VISCOSE
© 15% CASHMERE
§ 00 5% ELASTANE
$95 MADE IN CHINA
```

### PaddleOCR (RapidOCR)

**tag1-easy**
```text
65%POLYESTER
35%COTTON
MADEINBANGLADESH
RN54867CA23459
```

**tag2-medium**
```text
SHELL/EXTERIEUR/EXTERIOR
80%WOOL/LAINE/LANA
20%POLYAMIDE/NYLON
LININGIDOUBLUREIFORRO
100%VISCOSE
DRYCLEANONLY
NETTOYAGEASEC
MADEINPORTUGAL
```

**tag3-hard**
```text
45%COTTON
20% W00L
15%VISCOSE
15%CASHMERE
5% ELASTANE
MADE IN CHINA
```

### docTR (OnnxTR)

**tag1-easy**
```text
65% POLYESTER
35% COTTON
MADE NI BANGLADESH
RN 54867 CA 23459
30
I - P
```

**tag2-medium**
```text
SHELL/ EXTÉRIEUR N EXTERIOR
80% WOOL/LAINE/LANA
20% POLYAMIDE/NYLON
08O3/38078anoa/ONINIT
100% VISCOSE
DRY CLEAN ONLY
NETTOYAGE A SEC
MADE IN PORTUGAL
```

**tag3-hard**
```text
45% COTTON
20% WOOL
15% VISCOSE
15% CASHMERE
5% ELASTANE
MADE NI CHINA
```

### How the tests were run

- Tesseract.js 7.0.0 in Node 22, English model (`eng`, the default "best_int" version), default settings.
- PaddleOCR through `rapidocr_onnxruntime` (Python, CPU), default models.
- docTR through `onnxtr` (Python, CPU), `ocr_predictor(assume_straight_pages=False, detect_orientation=True)`.
- "Greyscale and contrast" = resize so the longest side is 1500 px, greyscale, auto-contrast (the same steps the epic plans to do on a canvas).
- "Crop/straighten" = rotated back by 13° and cropped to the tag by hand, as a user would with a crop tool.
