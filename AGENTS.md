# Camera Filter Studio agent guide

- Native Kotlin/Compose Multiplatform utility. Keep the shared profile engine and parser independent of desktop/Android UI and file pickers. Never replace discovered byte-compatible behavior with an inferred approximation; preserve `.pro` and `.air` golden fixtures and attributed reference code.
- JDK 17 and the repository Gradle wrapper are the baseline. Run `./gradlew --no-daemon :composeApp:desktopTest`; Android integration additionally needs SDK API 35 and `./gradlew --no-daemon :composeApp:assembleDebug`. Use the Windows wrapper on Windows.
- For fixture changes run `node reference/generate-goldens.js` and inspect the goldens diff intentionally. [.github/workflows/packages.yml](.github/workflows/packages.yml) builds the two macOS architectures, Windows MSI and Android test APK; run the packaged engine check on the supported desktop host.
- Keep the app offline and free of telemetry. Use disposable photo/profile fixtures, not a live SD card. Add localized en, pt-BR and es UI labels using native resource mechanisms without changing model IDs or binary data.
- A green packaging workflow does not authorize release publication or imply the preview artifacts are signed/notarized for public distribution.
