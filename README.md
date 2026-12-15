# Just PDF to Image

Android utility by **2bornot**. Converts PDF pages to PNG/JPEG offline, and extracts original JPEG streams without re-encoding.

- Package: `com.hsiwan.pdfimage`
- Current public version: `1.3.1` (versionCode 5)
- Free, no ads, no account, no `INTERNET` permission, fully offline
- Korean / English

## Layout

| Path | Contents |
|---|---|
| `project/` | Android source (Java 17, AGP 8.10.1, Gradle 8.11.1) |
| `HANDOFF/` | Development handoff documents, `STATE.json`, `TASKS.md` |

## Distribution

Google Play is the primary channel. GitHub releases are frozen at `v1.3.1`. The Play build is signed with a separate upload key kept in a private signing vault, never in this repository.

## Build note

`project/gradlew` is a stub and `gradle-wrapper.jar` is not committed. Use a system Gradle 8.11.1 or CI `setup-gradle` instead of `./gradlew`.
