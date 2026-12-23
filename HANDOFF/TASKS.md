# TASKS — 2026-11-26, updated 2026-12-24 (v1.4.0 device test and signing procedure)

## Approved active tasks
**v1.4.0 — image → PDF and the rename to Just PDF & Image.** Source is complete on `main` and compiles.
The on-device checklist and the AAB signing procedure are both written and waiting to be executed.
Build, signing and publication are **blocked**: the Google Play personal developer registration fee is not secured yet.

## v1.4.0 — image → PDF (source complete 2026-12-24)

> **Correction to an earlier decision.** The recorded plan was to sign the Play AAB by replacing the signature block of the published v1.3.1 AAB so the payload stayed byte-identical. That only works if the first Play upload is v1.3.1. v1.4.0 carries new code, so its AAB must be built from source. The signing step itself does not change — the unsigned AAB is signed with the upload key by `jarsigner`. Only the input changed. Details in `HANDOFF/AAB_SIGNING_PROCEDURE.md` section 0.

- [x] Added `ImageToPdfEngine.java`. Uses `android.graphics.pdf.PdfDocument` for pages and `android.media.ExifInterface` for camera rotation. No new dependency, no new permission.
- [x] Page sizes: A4 (595×842 pt), Letter (612×792 pt), fit-to-image (longest side 842 pt).
- [x] Placement: fit (contain, may leave margins) and fill (cover, crops edges). No stretch option exists by design.
- [x] Margins 0 / 14 / 28 pt, resolution 150 / 200 / 300 DPI. Resolution only downsamples; the source is never upscaled.
- [x] Per-page pixel budget capped at 18 MP and decoded with `inSampleSize`, so a 12 MP photo never lands in memory at full ARGB size.
- [x] Pages are written to `cacheDir` first and copied to the `ACTION_CREATE_DOCUMENT` target only after the whole document succeeds. A mid-run failure cannot leave a truncated PDF.
- [x] Image list keeps the picked order as the page order, with ↑↓ reordering and sorting by file name or last-modified time.
- [x] Thumbnails load off the UI thread on the existing single-thread executor.
- [x] Mode switch between PDF → image and image → PDF; the PDF → image path is unchanged.
- [x] Renamed `app_name` to **Just PDF & Image** in `values/` and `values-ko/`. `applicationId` stays `com.hsiwan.pdfimage`.
- [x] `versionCode 6`, `versionName 1.4.0`.
- [x] Fixed the literal `\n` in the English subtitle and the hardcoded footer version string.
- [x] Updated `RELEASE_NOTES.md`, `STORE_LISTING_KO_EN.md`, both READMEs, `STATE.json` and this file.
- [x] Compilation verified by the nonpublishing CI: run `51412893563` completed/success on `main` at `1a48a8bba9` (2026-12-23T18:58Z). PageSelection tests, `assembleDebug`, `assembleRelease` and `bundleRelease` all passed. Debug APK 9,095,769 bytes, 18,122 bytes larger than the v1.3.1-source build — the new code only, no dependency added.
- [x] Wrote the on-device checklist: `HANDOFF/DEVICE_TEST_v1.4.0.md` — 44 checks in 12 groups (T1–T12), plus T13 for the in-place update, which needs the release signature. Written 2026-12-24, **not yet executed**.
- [ ] Execute the on-device checklist and fill in its result table. Ordering, EXIF rotation, fit vs fill and the file size at each DPI are the four that decide whether this ships.
- [x] Designed the AAB signing procedure: `HANDOFF/AAB_SIGNING_PROCEDURE.md` — one-shot upload-key workflow, build/sign/verify workflow, Play Console steps and the rejection table. Designed 2026-12-24, **not yet executed**.
- [ ] Build and sign the v1.4.0 AAB once the Play fee is secured.

## Blocked / waiting
- Google Play personal developer registration fee — not secured. Blocks the v1.4.0 build, signing and the first Play upload.
- Play requires 12 testers for a 14-day closed test on new personal accounts, plus a Privacy Policy URL even for an app that collects nothing.

## Completed handoff (documentation, not app development)
- [x] Verified latest public release v1.3.1 and its signed APK, signed AAB, source ZIP, and GitHub Actions success.
- [x] Preserved product identity and developer "2bornot", KO+EN.
- [x] Downloaded official v1.3.1 source ZIP in GitHub Actions, SHA-256 verified and restored original Java/Gradle source under project/.
- [x] Added nonpublishing handoff CI workflow for future approved development.
- [x] Wrote handoff documents and ready-to-paste starter prompt.

## Repository migration — 2026-12-15
- [x] Moved the app out of the shared `sangkukzoa-ctrl/assets` repository into the dedicated `sangkukzoa-ctrl/JustPDFtoImage`.
- [x] Copied the `v1.3.1` and `v1.3.0` releases; all 8 asset SHA-256 digests match the originals.
- [x] Flattened the source to `project/` on `main`; the `pdfimage-handoff/2026-11-26` branch no longer exists.
- [x] Rewrote every handoff document that still pointed at `sangkukzoa-ctrl/assets`.
- [x] Repointed `.github/workflows/pdfimage-handoff-ci.yml` from the deleted handoff branch to `main`.
- [x] Confirmed the first nonpublishing CI run in the dedicated repository: run `49571017937` completed/success on `main` at `5a608ebde0` (2026-12-15T15:07:08Z).
- [x] Stored the Naver blog post in `blog/`; the original is preserved verbatim and the published copy differs only in the three repointed links.
- [x] The user pasted the updated post into the Naver blog (confirmed 2026-12-16).

## Migration closure — 2026-12-16
- [x] Re-verified all 8 release assets by sha256 digest and byte size between `assets-human-only` and this repository. 8/8 identical.
- [x] Deleted release `v1.3.1` (id 436087857) and release `v1.3.0` (id 435513786) from `sangkukzoa-ctrl/assets-human-only`.
- [x] Deleted tag `v1.3.1` and tag `v1.3.0` from the same repository.
- [x] Verified the removal: both release endpoints return 404, `git/matching-refs/tags/v1.3` returns `[]`, no pdfimage ref among 89 refs, no branch, no file on `main`.
- [x] Verified the destination survived: the release page, the v1.3.1 APK and the v1.3.0 APK all return HTTP 200.
- [x] Migration is closed. Zero JustPDFtoImage residue remains in `assets-human-only`.

## Known stale artifacts (intentional, do not treat as current)
- `HANDOFF/JustPDFtoImage_ChatLLM_Handoff_20261126.zip` is the 2026-11-26 snapshot. The live files in `HANDOFF/` are authoritative.
- `.github/workflows/pdfimage-release.yml` and `pdfimage-release-v131.yml` are historical records pinned to deleted branches. They refuse to overwrite an existing release.
- `.github/workflows/pdfimage-handoff-export.yml` and `pdfimage-handoff-materialize.yml` are one-shot historical tools pinned to the deleted handoff branch.
- `project/README.md` still mentions `.github/workflows/build.yml`, which does not exist.

## Session startup acceptance
The next model should confirm repo/branch and project source are readable, read `STATE.json` for the current version, and report **v1.4.0 source complete, build blocked on the Play fee**. It should not silently initiate a build or a release.

## Future work request record template (fill ONLY after user instruction)
Task ID:
Requested by user:
Scope:
Constraints:
Approved acceptance criteria:
Affected files:
Branch:
Last confirmed commit:
Build/run URL:
Tests performed:
Release permission (YES/NO):
Results:
Remaining/blocked:
Next exact action:

## Prohibited premature to-dos
- No exhaustive new feature roadmap unless user requests it.
- No store resubmission plan or payments.
- No production signing key upload to source control, ChatLLM attachments, logs, or artifact.
- No APK publication based only on compile success.
- Do not add PDF+image page merging, JPG↔PNG conversion or PDF encryption without an explicit request. They were considered and deliberately left out of v1.4.0.
