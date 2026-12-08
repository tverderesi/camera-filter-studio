# Built-in looks

Presets choose one valid set of camera-specific controls. They do not import
a separate color map, modify the selected photo, or change the profile format.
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

The **Presets** tab displays a horizontal tray of illustrated film canisters. A selected roll has a
check mark as well as a different outline. When a look has a film reference, the
picker shows it beneath the tray.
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

## Smoke test

On Android and desktop, select a disposable colorful photo. Open the Presets
tab, then choose Warm Film while Before is visible. Verify that the UI switches to After, both the
preview changes, switching back to Editor exposes the same values, and Undo in
the Presets tab restores the previous values. Choose Mono
and verify the image loses color. In Editor, adjust saturation and use Export.
Return to Presets and verify the Mono roll deselects and Undo disappears. Repeat with a PRO camera and an
AIR camera; reopening each generated file should preserve the controls.
