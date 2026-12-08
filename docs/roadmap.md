# Camera Filter Studio product roadmap

Camera Filter Studio has two jobs: build a custom profile for a supported
camera, and edit a photo you already took. Neither requires an account or
uploads your images.

| Milestone | What to build | Done when |
| --- | --- | --- |
| Camera profiles | Keep the existing Editor for camera-specific controls and `.pro` / `.air` export. | Existing format fixtures still pass; switching tabs does not reset a profile. |
| Film tray | One searchable tray of film looks with original tonal swatches and credited cartridge photography in both Camera Profiles and Photo Editor. Each tab has its own chosen look, undo, and adjustments. | A look can be selected with touch or keyboard, previewed, undone, and exported on both profile families or an edited PNG. Real film names are references, not stock simulations. |
| Photo Editor | Open a local picture, crop, rotate, and tune light and color in Photo Editor. Preview and reset edits; save an edited copy, never overwrite the source. | The same edit is visible in preview and in the exported file, and switching tabs preserves both the independent photo edits and the camera profile. Run pixel fixtures and a picker-to-export smoke test on Android and desktop. |
| Better photo workflow | Select crop region, straighten, non-destructive edit history, save reusable photo looks, and choose PNG or JPEG with an explicit quality setting. Consider applying a camera look to a photo as a deliberate action. | Preview remains responsive on large photos; orientation, transparency, cancellation, and failure are tested. Size limits and export metadata behavior are visible. |
| Distribution | Keep the Android, Windows, and macOS previews downloadable; offer a new version only after all artifacts are built and verified. | Published assets match the checked commit and hashes, and are clearly labeled for signing status. |

Film references describe the intended mood, not calibrated stock or scanner simulations.
