# Built-in looks

Both Camera Profiles and Photo Editor have the same searchable tray. In Camera
Profiles a look fills the controls for the selected camera. In Photo Editor it
affects the edited pixels, not the source file or the camera profile.
These are original looks inspired by broad photographic editing styles:

| Look | Intent |
| --- | --- |
| Original | Neutral controls for the camera family |
| Bright Editorial | A brighter image with crisp contrast and slightly subdued color |
| Warm Film | A warmer palette and natural saturation; Kodak Portra 400 reference |
| Cool Fade | A cooler palette with lifted midtones and muted color |
| Vivid Color | Stronger color and deeper contrast; Fujichrome Velvia 50 reference |
| Mono | Neutral-contrast black and white |
| Hard Mono | Deeper, more contrasty black and white; Kodak Tri-X 400 reference |

Both tabs display the selected look on a small display panel, above the
searchable tray. Each tile shows an original 2D cartridge drawing. The artwork
uses a bold outline, solid color fills, and a flat shadow. It has no printed text or branding. The stock name sits below the look name and
is included in search. A selected tile has a distinct outline and accessible
selection state.

The drawings can be regenerated with `python3 tools/render-film-drawings.py`
and Inkscape. Neither the supplied design reference nor product photography
is included in the app.
These approximate editing styles are not measured film simulations, official film
profiles, or reproductions of another app’s presets.

| Editor action | Preview and controls | Undo |
| --- | --- | --- |
| Switch tabs | The same preview and current parameters stay active | Keep the existing undo |
| Choose a different preset | Load its values for the current camera; show After | Restore the previous values, including custom edits |
| Tap the already active preset | Show After; no values change | Keep the existing undo |
| Adjust any slider | Regenerate the preview and profile from the adjusted values | Clear preset undo; never discard later manual edits |
| Undo preset | Restore the snapshot from the latest selection | Consume the snapshot |
| Reset, import a profile, or change camera | Use default or imported values, as before | Clear the snapshot |

The selected roll indicates an exact match to all seven controls. Custom
settings select no roll. Original is neutral for its camera family; for AIR,
brightness and contrast have offsets that differ from PRO. Preset export
always uses the same engine as a manually entered equivalent.

**Shuffle preset** chooses a different result from the current search where
one exists. On Android devices with an accelerometer, **Shake to shuffle**
is an optional session setting. It listens only while the app is active and the
shuffle controls are visible. Motion data is neither saved nor sent anywhere.

## Smoke test

On Android and desktop, open a disposable colorful photo in Photo Editor. Search
for Portra, select Warm Film and save an edited copy in the original format.
The exported image should
match the preview. Switch to Camera Profiles and verify its controls and
selected look are unchanged. Select Mono on a camera preview and check the
camera profile export; repeat for both PRO and AIR cameras. Switch back to
Photo Editor and verify its selected look and crop are unchanged.
