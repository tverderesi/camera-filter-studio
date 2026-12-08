# Photo editing

Photo opens a separate local image, applies a centered aspect crop, quarter-turn
rotation, brightness, saturation and an optional film look, and saves a new PNG. Image edits have no
effect on the separate camera-profile settings, and there's no cloud upload.
Opening a new photo resets the photo controls. Switching tabs leaves them alone.

The preview and export use the same pixel transformation. To bound memory, the
long edge of loaded images is capped at 3072 pixels (the exact sampled dimensions
can vary by decoder). Desktop currently supports formats installed in Java
ImageIO, such as JPEG and PNG. Original EXIF data is not copied to exports.

Desktop refuses an existing destination even if the file dialog allowed it.
Android uses the system Create Document picker, which creates new content;
the app also rejects a returned document matching the input. Neither exporter
changes the original. The current session is kept in memory, so it is not
saved across app restart until the user exports a copy.

## Smoke test

Open a disposable photo, select square, rotate right, pick a film look, then
switch tabs and back. Confirm the edits stayed put and the camera profile values
did not change. Save to a new filename, reopen that PNG in a viewer and check
size, orientation, and color. Cancel a second save and confirm no file appears.
On desktop, choose an existing target and confirm its bytes are unchanged.
