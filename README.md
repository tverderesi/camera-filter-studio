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

### Preview releases

A push to `main` always checks the four installers. If the squashed commit history since the
latest reachable version tag has a Conventional Commit that warrants a release, the
[semantic-release commit analyzer](https://github.com/semantic-release/commit-analyzer)
plans a new preview. Use `fix:` (patch), `feat:` (minor) or a breaking-change marker
(major) in the PR title or resulting commit. Docs, tests and chores alone do not release.
For example, a fix after `v0.1.0-preview.1` makes `v0.1.1-preview.1`. Pull requests
and manual workflow runs plan only, without creating releases or tags.

Only the release job can write. It checks the current `main` SHA and the exact four
installers and checksums from its own run, creates the version tag at that tested SHA,
then stages the files and verifies the draft before publishing. All of these builds stay
marked **prerelease** and cannot replace a stable download as GitHub's latest release.
No package-registry publishing or extra token is required.

You can still push a new `vMAJOR.MINOR.PATCH` version tag (optionally with a SemVer prerelease
suffix) for a commit on `main` containing this workflow. A manual tag uses identical installer
checks and prerelease labeling. No workflow overwrites an existing release or draft.
After a failed upload, inspect the existing tag and any draft rather than moving a tag or
overwriting assets.

To see what would release locally (Node 24, no GitHub credentials):

```sh
npm --prefix .github/release-tools ci --ignore-scripts --no-audit --no-fund
npm --prefix .github/release-tools test
node .github/release-tools/plan.ts . HEAD
```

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

Choose the camera and tap a film canister in the **Presets** tab: Original, Bright Editorial, Warm Film, Cool Fade,
Vivid Color, Mono, or Hard Mono. Each look updates the shared preview and the same seven controls used for export in **Editor**. **Undo preset** restores the previous settings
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

See the [product roadmap](docs/roadmap.md) for the standalone photo editor and upcoming features.
