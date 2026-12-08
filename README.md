# Camera Filter Studio

An offline Compose Multiplatform utility for generating and inspecting filter profiles used by small
screenless cameras. It targets Android, macOS, and Windows and contains no accounts, telemetry, backend, or production
network access.

Supported models are D53, D50, D80, V08 Pro (`.pro`) and D72/DC08 (`.air`). Compatibility was reverse-engineered
from the supplied archived client-side implementation of `diycamerafilters.com`; the original relevant scripts
are retained under `reference/`. This project is not affiliated with that website or any camera manufacturer.

## Features

- Exact shared Kotlin generators for the two discovered profile families
- Camera-specific ranges and defaults
- Defensive `.pro`/`.air` parser with raw CCM and RGB LUT inspection
- Compact dark/light Compose UI
- Desktop open/save dialogs on macOS and Windows
- Android Storage Access Framework import/export
- Before/after photo approximation and multi-photo camera/SD-card import
- Byte-sensitive engine and parser tests

## Standalone builds

Download installers directly from [GitHub Releases](../../releases). The [Standalone packages workflow](../../actions/workflows/packages.yml) also provides test-build artifacts.

| Platform | Package |
| --- | --- |
| Apple silicon Mac | `CameraFilterStudio-macOS-arm64.dmg` |
| Intel Mac | `CameraFilterStudio-macOS-x64.dmg` |
| Windows x64 | `CameraFilterStudio-Windows-x64.msi` |
| Android 8+ | `CameraFilterStudio-Android-debug.apk` |

The desktop packages bundle Java and the app works offline once installed. These are development builds:
macOS packages are not notarized, Windows installers are not Authenticode-signed, and the APK is
debug-signed, not intended for a store release.

### Cut a release

After merging and testing on `main`, push a **new** version tag, such as `v0.1.0-preview.2` for a
prerelease or `v0.1.0` for a regular release. Use `vMAJOR.MINOR.PATCH`, optionally with a SemVer
prerelease suffix. The tag must point to a commit on `main` that contains the release workflow.
The workflow builds and tests every platform, verifies the four installers, and adds `SHA256SUMS.txt`
before publishing the draft. Existing releases and drafts are not overwritten. If an upload fails after a
draft was created, review that draft before publishing or removing it; rerunning will not overwrite it.

### Build locally

Use JDK 17 and Android SDK platform 35 with Build Tools 35.0.0. The checked-in, checksum-pinned Gradle
wrapper needs no separate Gradle install. Desktop installers are built on their target OS; Windows
MSI packaging also requires WiX 3.

```sh
./gradlew :composeApp:desktopTest             # shared and byte-for-byte website fixture tests
./gradlew :composeApp:run                     # run the desktop app from source
./gradlew :composeApp:packageDmg              # macOS only
./gradlew :composeApp:assembleDebug           # Android APK
```

On Windows:

```powershell
.\gradlew.bat :composeApp:packageMsi
```

Each packaged desktop launcher also supports `--verify-profile-engine`, a headless check that exercises
both export families with the actual bundled runtime. To check that the fixtures still match the archived
JavaScript, run `node reference/generate-goldens.js` then `git diff --exit-code -- reference/goldens`.

## Use

Choose the camera and tap a look in **Presets**: Original, Warm Film, Cool Fade, or Mono. Each look updates
the preview and the same seven controls used for export. **Undo preset** restores the previous settings
until you make a manual adjustment, switch cameras, reset, or import another profile. You can inspect the
generated CCM/LUT under **Advanced** before exporting. On Android, the system document picker chooses the
destination. On desktop, use the file-save dialog.
Copy the resulting single `.pro` or `.air` file to the root of the camera SD card; the source site warns that a
camera selects the first compatible custom file when several are present.

Profile import is available on desktop and Android. The parser validates line counts, header, CCM, and LUT sizes. A profile reveals
its family but not its exact model. The header sliders are recoverable; the app does not invent inverse slider
values from arbitrary matrices or LUTs.

## Photos and preview

**Preview photo** applies the exposed CCM plus brightness/contrast as a fast display approximation. It does not
apply the exported per-channel gamma LUTs or reproduce the complete camera ISP. **Import from camera** copies multiple selected images into
`Pictures/Camera Filter Studio` on Android 10+ through MediaStore. No blanket storage permission is requested.

See [docs/profile-format.md](docs/profile-format.md) for the observed representation and math.

## Layout

- `composeApp/src/commonMain`: engine, parser, and shared UI
- `composeApp/src/androidMain`: Android document import/export and activity
- `composeApp/src/desktopMain`: macOS/Windows JVM dialogs and entry point
- `composeApp/src/commonTest`: engine/parser tests
- `reference`: untouched compatibility implementation and archived site
