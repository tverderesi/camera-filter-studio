# Photo editing

Photo opens a separate local image, applies a centered aspect crop, quarter-turn
rotation, brightness, saturation and an optional film look, and saves an independent copy in the input image format. Image edits have no
effect on the separate camera-profile settings, and there's no cloud upload.
Opening a new photo resets the photo controls. Switching tabs leaves them alone.

The preview and export use the same pixel transformation. To bound memory, the
long edge of loaded images is capped at 3072 pixels (the exact sampled dimensions
can vary by decoder). The app detects the format from decoded bytes, not the
source filename. Desktop writes JPEG, PNG, BMP and single-page TIFF when the
ImageIO writer is available. Android writes JPEG, PNG and static WebP (WebP
requires Android 9 or newer so the app can identify animations). If there is
no supported same-format writer, the app reports that instead of converting
the photo to a different format. These are fresh encodes; original EXIF data
is not copied to exports, and JPEG is re-encoded with loss.

Desktop refuses an existing destination even if the file dialog allowed it.
Android uses the system Create Document picker, which creates new content;
the app also rejects a returned document matching the input. Neither exporter
changes the original. The current session is kept in memory, so it is not
saved across app restart until the user exports a copy.

## Smoke test

Open a disposable photo, select square, rotate right, pick a film look, then
switch tabs and back. Confirm the edits stayed put and the camera profile values
did not change. Save to a new filename, reopen the new file in a viewer and check
size, orientation, and color. Cancel a second save and confirm no file appears.
Repeat with a JPEG and inspect the saved format. On desktop, choose an existing
target and confirm its bytes are unchanged.
