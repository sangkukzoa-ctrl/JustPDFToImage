# Just PDF & Image

Android utility by **2bornot**. Converts PDF pages to PNG/JPEG offline, extracts original JPEG streams without re-encoding, and combines images into a single PDF.

- Package: `com.hsiwan.pdfimage`
- Current source version: `1.4.3` (versionCode 9)
- Last published version: `1.4.3` (versionCode 9)
- Free, no ads, no account, no `INTERNET` permission, fully offline
- Korean / English

## Layout

| Path | Contents |
|---|---|
| `project/` | Android source (Java 17, AGP 8.10.1, Gradle 8.11.1) |
| `HANDOFF/` | Development handoff documents, `STATE.json`, `TASKS.md` |
| `blog/` | Versioned copies of the published Naver blog posts |

## Distribution

GitHub releases are the current channel. The fixed download URL is `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/download/pdfimage-latest/JustPDFandImage.apk`; versioned releases are tagged `v1.4.3` and earlier. Google Play registration is postponed until the fee is secured. Release builds are signed in a private signing vault (`signing-vault`), never in this repository.

An APK distributed outside Play triggers three Android confirmations before it installs. The exact screens, the button to press on each, and a reusable Korean/English block for the blog and release notes are in [`blog/install-guide-sideload.md`](blog/install-guide-sideload.md).

## Build note

`project/gradlew` is a stub and `gradle-wrapper.jar` is not committed. Use a system Gradle 8.11.1 or CI `setup-gradle` instead of `./gradlew`.
