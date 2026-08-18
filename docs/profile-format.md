# Camera profile format

This document records behavior observed in the archived client-side implementation of
`diycamerafilters.com`. It describes what the supplied JavaScript writes, not undocumented camera ISP behavior.

## Camera mapping

| Website label | Internal selector | Family | Extension |
|---|---|---|---|
| D53 | `extended` | Pro | `.pro` |
| D50 | `fine` | Pro | `.pro` |
| D80 | `professional` | Pro | `.pro` |
| V08 Pro | `newV08Pro` | Pro | `.pro` |
| D72 | `D72Kamera` | Air | `.air` |
| DC08 | `DC08Kamera`, normalized to `D72Kamera` | Air | `.air` |

Every download is named `camera.pro` or `camera.air`. Cameras within a family share one generator.

## Common header

Line 1 has seven comma-and-space separated values:

`brightness, contrast, saturation, hue, gammaR, gammaG, gammaB`

Saturation, contrast (Pro only), and gamma values are serialized with exactly two decimals. Air brightness
and contrast are integers. The UI imports these seven values directly; it does not invert the matrix or LUT.

## Pro family

The file has seven lines: header; three CCM rows; R, G, and B LUT rows. CCM row 1 and row 2 contain a trailing
comma followed by a space before the newline; row 3 does not. Each LUT contains 256 decimal integers separated
by comma-space.

Ranges/defaults: brightness `-255..255`, step 1, default 0; contrast `0..2`, step .1, default 1; saturation
`0..4`, step .1, default 1; hue `0..360`, step 1, default 0; each gamma `.1..2`, step .1, default 1.

The CCM is `saturationMatrix × hueRotationMatrix`. Luminance weights are 0.2126, 0.7152, 0.0722. Each result
is clamped to `[-2,2]`, multiplied by 1024, then JavaScript-rounded. LUT input `i` is transformed as follows:

1. `x = clamp(i/255 + brightness/255, 0, 1)`
2. `x = clamp((x - .5) × contrast + .5, 0, 1)`
3. channel result = `round(pow(x, 1/gamma) × 255)`

## Air family

The file has 28 lines: header; three CCM rows; then 8 lines of 128 values for each of R, G, and B. All gamma
table lines except the eighth in each channel end in a trailing comma. Each channel therefore has 1024 values.

Ranges/defaults: brightness and contrast `0..255`, step 1, default 128; saturation `0..2`, step .01, default 1;
hue `-180..180`, step 5, default 0; gamma `.1..2`, step .1, default 1.

The neutral CCM is exactly `diag(256)`. Zero saturation is nine `85` values. Otherwise the generator builds a
luminance-weighted saturation matrix (0.299, 0.587, 0.114), optionally multiplies it by its RGB hue matrix,
multiplies by 256, JavaScript-rounds, and clamps each entry to `[-512,511]`.

For gamma `g`, table entry `i` is `clamp(round(pow(i/1023, 1/g) × 4095), 0, 4095)`.
Brightness and contrast are present in the Air header but do not affect the serialized CCM or gamma tables.

## Parsing and uncertainty

The archived site detects an imported file by extension, parses the first four lines, and uses only the header
to restore sliders. Camera model cannot be uniquely recovered from a profile because every model in a family
shares the same representation. Camera firmware behavior, processing order, white balance, demosaicing,
denoising, sharpening, and whether header fields are interpreted independently remain unknown.
