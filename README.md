# Camera Filter Studio

An offline Compose Multiplatform utility for generating and inspecting filter profiles used by small
screenless cameras. It targets Android and macOS and contains no accounts, telemetry, backend, or production
network access.

Supported models are D53, D50, D80, V08 Pro (`.pro`) and D72/DC08 (`.air`). Compatibility was reverse-engineered
from the supplied archived client-side implementation of `diycamerafilters.com`; the original relevant scripts
are retained under `reference/`. This project is not affiliated with that website or any camera manufacturer.

## Features

- Exact shared Kotlin generators for the two discovered profile families
- Camera-specific ranges and defaults
- Defensive `.pro`/`.air` parser with raw CCM and RGB LUT inspection
- Compact dark/light Compose UI
- Native macOS open/save dialogs
- Android Storage Access Framework export
- Before/after photo approximation and multi-photo camera/SD-card import
- Byte-sensitive engine and parser tests

## Build

Requirements: JDK 17, Android Studio with Android SDK 35, and a current Gradle installation or generated wrapper.

```shell
gradle wrapper --gradle-version 8.11.1
./gradlew desktopRun
./gradlew desktopTest
./gradlew assembleDebug
./gradlew packageDmg
```

The current execution environment had JDK 17 but no Gradle executable, so the wrapper and binaries could not
be produced here. Opening the directory in Android Studio will import the Gradle Kotlin DSL project.

## Use

Choose the camera, adjust the seven controls, optionally inspect the generated CCM/LUT under **Advanced**, and
export. On Android, the system document picker chooses the destination. On macOS, use the native save dialog.
Copy the resulting single `.pro` or `.air` file to the root of the camera SD card; the source site warns that a
camera selects the first compatible custom file when several are present.

Import is available on desktop. The parser validates line counts, header, CCM, and LUT sizes. A profile reveals
its family but not its exact model. The header sliders are recoverable; the app does not invent inverse slider
values from arbitrary matrices or LUTs.

## Photos and preview

**Preview photo** applies the exposed CCM plus brightness/contrast as a fast display approximation. It cannot
reproduce the complete camera ISP. **Import from camera** copies multiple selected images into
`Pictures/Camera Filter Studio` on Android through MediaStore. No blanket storage permission is requested.

See [docs/profile-format.md](docs/profile-format.md) for the observed representation and math.

## Layout

- `composeApp/src/commonMain`: engine, parser, and shared UI
- `composeApp/src/androidMain`: Android document export and activity
- `composeApp/src/desktopMain`: macOS/JVM dialogs and entry point
- `composeApp/src/commonTest`: engine/parser tests
- `reference`: untouched compatibility implementation and archived site
