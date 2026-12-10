# Portable camera recipe v1

Keep a look separate from the narrower PRO and AIR camera formats. Seven
portable controls generate both native files. Extra edits and source references
round-trip in the recipe but are not applied by the native exporter. This is
not a proprietary-preset importer, full photo renderer, or a claim of equal
rendering across cameras.

The first line is camera-recipe/v1. Subsequent lines are lowercase key = value
pairs. Blank lines are allowed. Use UTF-8 (optional BOM) and a file of at most
8 KiB. Duplicate and unknown keys are rejected. There is no code, embedded asset,
asset lookup, or interpolation directive.

| Required field | Range | Meaning |
| --- | --- | --- |
| brightness | −1 to 1 | Relative brightness offset; zero is neutral. |
| contrast | 0 to 2 | Contrast multiplier; one is neutral. |
| saturation | 0 to 2 | Saturation multiplier; one is neutral. |
| hue | −180 to 180 | Signed degrees; zero is neutral. |
| gamma-r, gamma-g, gamma-b | 0.1 to 2 | Per-channel gamma; one is neutral. |

| Optional retained field | Syntax |
| --- | --- |
| curve.master, curve.red, curve.green, curve.blue | 2–64 semicolon-separated input,output integer pairs from 0 to 65,535, with strictly increasing input. |
| hsl.red, hsl.orange, hsl.yellow, hsl.green, hsl.aqua, hsl.blue, hsl.purple, hsl.magenta | hue,saturation,lightness integers from −100 to 100. |
| split-tone | shadowHue,shadowSaturation,highlightHue,highlightSaturation,balance; hues 0–360, saturations 0–100, balance −100 to 100. |
| grain | amount,size,roughness integers from 0 to 100. |
| source.profile, source.process | Descriptive labels, 1–128 characters with no controls. Do not embed profiles or run source processes. |
| unsupported | Comma-separated unavailable features: camera-profile, color-lookup, grain, local-masks, selective-color, tone-curve, white-balance, other. |

Synthetic example:

    camera-recipe/v1
    brightness = 0.08
    contrast = 1.12
    saturation = 0.92
    hue = -8
    gamma-r = 1.1
    gamma-g = 1
    gamma-b = 0.9
    curve.master = 0,180; 32768,35000; 65535,65200
    hsl.blue = -10,12,4
    split-tone = 215,10,38,7,-4
    grain = 16,35,40
    source.profile = Example camera profile
    source.process = Example process 3
    unsupported = local-masks

Pass **--compile-camera-recipe INPUT NEW_OUTPUT_DIRECTORY** to the desktop
executable to write camera.pro and camera.air without opening the editor. The
parent directory must exist. Existing directories and files are never
overwritten. If a filesystem error interrupts a write, check the new directory
for partial files. Keep the source recipe as the editable copy. The compiler
warns for each retained or unavailable field not in the exports, and for native
rounding.

PRO maps brightness to −255…255, contrast and saturation to tenths, and hue to
whole degrees in 0…359. AIR maps brightness to 0…255 around 128, contrast to
0…255 around 128, saturation to hundredths, and hue to five-degree steps. Both
use gamma tenths and the existing native engine for the matrix, LUT, and
encoding. AIR cannot store contrast exactly twice neutral: 256 clips to 255.
The reported effective multiplier is 255/128. Retained curves and other rich
fields stay in the base recipe.

## Add private packs to Studio

On either **Camera Profiles** or **Photo Editor**, tap **Import preset pack** and choose a
`.cfpack`. The same private collection is searchable in both tabs, with the
film collection shown below each imported preset name. Collection accordions
keep related looks together, and search opens only matching collections.
Search for `++` or `--` to show a specific variant. Open a photo before
applying a preset in **Photo Editor**. In **Camera Profiles**, select the target camera before
applying the look, then use the normal profile export. Importing the same pack
twice does not duplicate its entries; different variants stay separate.

The pack is offline UTF-8 text, at most 2 MiB and 1,000 entries. Its first line
is `camera-preset-pack/v1`. Each entry starts with its name, a tab and its
collection label; the next lines are one `camera-recipe/v1` recipe followed
by a line containing only `---`. Unknown versions and invalid entries reject
the entire import. Packs are stored privately on the device (not in Android
automatic app backup), never included in the installer, and use only the
camera-compatible approximation for the editor preview and exported photo.

## Convert a private folder of Lightroom presets

The offline helper accepts a directory of exported `.lrtemplate` text
presets. It writes a new directory with one editable recipe per supported
look and a manifest pairing the original relative path with that output.
Distinct source files such as `Example++` and `Example--` remain distinct;
the importer never guesses what the suffix means.

```sh
python3 tools/import-lightroom-recipes.py ./my-presets ./converted-presets \
  --compiler '/path/to/Camera Filter Studio'
```

Without `--compiler`, this only stages recipes. With the installed desktop
launcher, any native-compatible adjustments go through Studio’s existing
exporter for both formats. These are approximations, not Lightroom renders:
mapped global exposure, contrast and saturation can affect the exports;
selected curves, HSL, split toning and grain only stay in the editable recipe.
The manifest lists unhandled keys, unsupported files and failures. If the only
supported edits would be neutral in native files, no misleading neutral
camera profiles are generated. External profiles, .cube LUTs, and other
formats are not imported. Original files are not modified, and neither presets
nor converted files are bundled in the app or uploaded by this tool.
