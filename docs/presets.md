# Built-in looks

Presets choose one valid set of camera-specific controls. They do not import
a separate color map, modify the selected photo, or change the profile format.

| Editor action | Preview and controls | Undo |
| --- | --- | --- |
| Choose a different preset | Load its values for the current camera; show After | Restore the previous values, including custom edits |
| Tap the already active preset | Show After; no values change | Keep the existing undo |
| Adjust any slider | Regenerate the preview and profile from the adjusted values | Clear preset undo; never discard later manual edits |
| Undo preset | Restore the snapshot from the latest selection | Consume the snapshot |
| Reset, import a profile, or change camera | Use default or imported values, as before | Clear the snapshot |

The selected chip indicates an exact match to all seven controls. Custom
settings select no chip. Original is neutral for its camera family; for AIR,
brightness and contrast have offsets that differ from PRO. Preset export
always uses the same engine as a manually entered equivalent.

## Smoke test

On Android and desktop, select a disposable colorful photo, then choose Warm
Film while Before is visible. Verify that the UI switches to After, both the
preview and controls change, and Undo restores the previous values. Choose Mono
and verify the image loses color. Adjust saturation, verify the Mono chip
deselects and Undo disappears, then use Export. Repeat with a PRO camera and an
AIR camera; reopening each generated file should preserve the controls.
