# TASKS — 2026-11-26, updated 2026-12-27 (UniversalQA output verification 8/8; the device checklist is down to 27 items in 7 sessions)

## Approved active tasks
**v1.4.0 — image → PDF and the rename to Just PDF & Image.** Source is complete on `main` and compiles.
The on-device checklist and the AAB signing procedure are both written and waiting to be executed.
Build, signing and publication are **blocked**: the Google Play personal developer registration fee is not secured yet.

## UniversalQA automated verification — 2026-12-27

Two external packages test the published v1.4.0 APK without a human driving the phone. They are built here and run by the user on Windows through UniversalQA Station 2.2.6. Neither package lives in this repository; the results are recorded here and in `STATE.json`.

**What these packages do not cover.** They assert what the UI shows. They do not check the file size at each DPI, the EXIF rotation result, the page content of the written PDF, or the bytes on disk. Those stay on the device checklist.

### Screen verification — PASS 7/7

- [x] `JustPDFImage_UniversalQA_TierA_API36_v1.4.0_r4.zip`, SHA-256 `d63dcbbd0c54feb9477e26281a45006ae077de93f862cec1c50b9d3014a0d94e`.
- [x] Run 2026-12-27 00:55:09 → 00:59:47 (4 min 38 s), `ANDROID_BOOTED`, 7 of 7 PASS, 0 FAIL, 0 ERROR, 0 BLOCKED, 100 steps.
- [x] Cases: `c1-pdf-panel-top`, `c2-pdf-panel-bottom`, `c3-mode-switch`, `c4-image-panel-sweep`, `c6-format-toggle`, `c7-privacy-dialog`, `c8-rotation-state`.
- [x] `c4` verifier recorded 19 of 19. `03   Page settings` was found in `sweep-1` through `sweep-4`, so the header was covered across four dumps rather than grazed once.
- [x] logcat across the seven cases: about 1.47 million lines, zero app-level errors.
- [ ] The run used the build immediately before the final ZIP. The only difference is `os.path.abspath` on the two verifier paths plus an exit-2 guard when the case output directory is missing; `job.json` parses identically. The final ZIP was not re-run and does not need to be.

**Why r2 failed and r4 does not.** r2 scrolled a fixed two swipes. Measured on the r2 dumps, the panel moves 346 px per swipe, which puts `03   Page settings` at y≈2002 in the resting state — 82 px below the 1920 viewport. One swipe brings it to y=1656 and a second pushes it back off the top, so a fixed count either misses it or overshoots it depending on load. r4 removes the count: six 350 px swipes with a dump after each, judged on the union of all seven dumps.

### Output verification — PASS 8/8 (v5, 2026-12-27)

The first file-picker package (`JustPDFImage_UniversalQA_TierB_API36_v1.4.0.zip`, SHA-256 `114508d2…49df8`, four picker cases) was never run. It was superseded by a suite that also verifies the written output, which is the part the screen package cannot see.

- [x] `JustPDFImage_QA_v5_20261227.zip`, 8,425,165 bytes, SHA-256 `736b2983b3209c3cfcf7e60b3dc7308d8e79359608c6de8c193d45f88026c172`. Revision `v1.4.0-output-api36-2026-12-27e`, API 36 only, 8 cases, 264 steps, APK `35eaa9f2…499f5`.
- [x] Run 2026-12-27 04:52:56 → 05:15:46 (22 min 51 s), `ANDROID_BOOTED`, 8 of 8 PASS, 0 FAIL, 0 ERROR, 0 BLOCKED, 264 steps. Report `QA_REPORT_STATION_20261227_045256_112731.zip`; inner `QA_REPORT.zip` SHA-256 `ebaf6986…dcd380`, 27,226,979 bytes.
- [x] Cases and steps: `b1-pdf-accumulate` 17, `b2-folder-picker` 17, `o1-image-order` 48, `o2-exif-rotate` 38, `o3-fill-cover` 36, `o4a-dpi150` 37, `o4b-dpi200` 34, `o4c-dpi300` 37.
- [x] Output verifier: 26 checks, 26 passed, 0 failed — order 6, page 4, fill 7, dpi 3 at each of 150/200/300.
- [x] Page order: 3 page objects on a 595×842 A4, image sizes `[280×180, 300×200, 320×240]` in the declared order.
- [x] EXIF rotation: page 421×842, image 100×200 — the portrait source came out upright, not sideways.
- [x] Cover: placement matrix `[8420, 0, 0, 842, -3912.5, 0]`, spanning x −3912.5…4507.5 and y 0…842 on a 595×842 page. Wider than the page and cropped, centred, full height — not letterboxed.
- [x] DPI: PNG 1500×1500 / 2000×2000 / 3000×3000, pulled at 29,842 / 44,337 / 78,950 bytes. The per-DPI file-size criterion is now measured, not assumed.
- [x] logcat across the eight cases: 1,557,573 lines, zero `FATAL EXCEPTION`, `ANR in` or `E AndroidRuntime`.

**How the suite got here.** v3 failed 7 of 8: multi-line `assert_text` values were compared as one string, the non-PDF cases never created the `/sdcard` folder they wrote into, and the scrollable panels needed more swipes than the fixed count. v4 fixed those and passed 7 of 8; the single failure, `o3-fill-cover`, was the verifier's fault — it read the page transform `cm` instead of the image-placement matrix. v5 tracks the CTM stack, so `o3` scores 7 of 7 and the suite is 8 of 8.

**Known limitation in the verifier.** `checks` is a module-level list, so calling `main()` twice in one process accumulates the pass count (6 → 10 → 17 → 20 → 23 → 26 when six cases ran in one process). The runner starts a fresh process per `verify_host`, so suite results are unaffected. Fix this before reusing the verifier as a batch tool.

### Blog post v1.4.0 — verified 2026-12-27

- [x] `blog/naver-post-v1.4.0.md` already exists and is written as the publish copy. Re-checked against the repository rather than rewritten: `minSdk 26` is Android 8.0 as the post states, `versionCode 6` / `versionName 1.4.0` match, issues are enabled, and the fixed download URL resolves (HTTP 200, 8,483,295 bytes) with `SHA256SUMS.txt` reporting `35eaa9f2…499f5`, the same hash the post prints.
- [ ] Publishing the post to Naver is a user action.

### Device checklist — 27 of 52 left, in 7 sessions

`HANDOFF/DEVICE_TEST_v1.4.0.md` holds 52 checks. Sixteen passed on the phone on 2026-12-23 and 2026-12-24 (T1, T2, T3-1..T3-5, T4-1..T4-3, T5-1, T5-2). Nine more were settled by the automation on 2026-12-27: T4-5, T4-6, T6-1, T7-2, T7-4, T9-1, T9-2, T12-1, T13-1.

- [x] `HANDOFF/DEVICE_TEST_REMAINING_v1.4.0.md` written. It carries only the 27 that are left, grouped into seven sessions A–G, each with the original pass criteria quoted.
- [ ] A — three photos: per-image delete, `.JPG` paste, order repeat, fit without cropping, no stretching, size shown, completion message and Open PDF (T3-6, T4-4, T5-3, T7-1, T7-5, T9-4, T11-5).
- [ ] B — fill, margins, landscape fit, 300 DPI zoom (T7-3, T8-1, T8-2, T9-3).
- [ ] C — landscape photo, screenshot PNG, gallery comparison (T6-2, T6-3, T6-4).
- [ ] D — 20 photos of 12 MP or more, progress, page count, leaving the app mid-run (T10-1..T10-4).
- [ ] E — cancel mid-run, cancel the picker, duplicate name, unreadable format (T11-1..T11-4).
- [ ] F — PDF to JPG, page range `1,3-5`, embedded JPEG extraction, several PDFs at once (T13-2..T13-5).
- [ ] G — airplane mode (T12-2).
- [ ] T14 still needs the release signature before it can run at all.

**Why T9-2 is settled but not identical.** The automated run measured 29,842 / 44,337 / 78,950 bytes from one 720×720 page, not from the three photos the checklist describes. The ordering the checklist asks about (300 > 200 > 150) is proven; the absolute numbers are not the ones the checklist's table was meant to collect.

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
- [x] Compilation verified by the nonpublishing CI: first green run `51412893563` at `1a48a8bba9` (2026-12-23T18:58Z); latest green run `51435485070` at `4566c73219` (2026-12-23T20:52Z). PageSelection tests, `assembleDebug`, `assembleRelease` and `bundleRelease` all passed. Debug APK 9,095,769 bytes, 18,122 bytes larger than the v1.3.1-source build — the new code only, no dependency added.
- [x] Wrote the on-device checklist: `HANDOFF/DEVICE_TEST_v1.4.0.md`. Revised the same day to 53 checks in 14 groups: 52 run on the debug APK (T1–T13) and T14 covers the in-place update, which needs the release signature. **Not yet executed**.
- [ ] Execute the on-device checklist and fill in its result table. Ordering, EXIF rotation, fit vs fill and the file size at each DPI are the four that decide whether this ships.
- [x] Designed the AAB signing procedure: `HANDOFF/AAB_SIGNING_PROCEDURE.md` — one-shot upload-key workflow, build/sign/verify workflow, Play Console steps and the rejection table. Designed 2026-12-24, **not yet executed**.
- [ ] Build and sign the v1.4.0 AAB once the Play fee is secured.

## v1.4.0 — output folder and naming (2026-12-24)

The earlier build asked the system dialog for a file name. That dialog can hand back a name with a
different extension, and it produced `T4-1`/`T4-2`/`T4-3` FAIL on the device. The flow is now:
the user picks a **folder**, types a **stem**, and the app alone writes the file.

- [x] `MainActivity` uses `ACTION_OPEN_DOCUMENT_TREE` for the image → PDF target. The system dialog never sees a file name.
- [x] The name field carries a stem only. An `InputFilter` strips anything extension-shaped as it is typed, `.pdf` is shown as a fixed suffix outside the field, and the field folds back to a stem on focus loss. `시험.pdf` becomes `시험`, `보고서.JPG` becomes `보고서`.
- [x] The status line under the button reads `저장 위치: <folder> / <stem>.pdf`.
- [x] `onSaveInstanceState` stores `outputPdfFolder` under `pdfFolder`; `restoreState` restores it through `PdfLayout.stripExtensions`, so a name saved by the previous build cannot come back with a doubled extension.
- [x] `refreshImageList` fills the field with a stem, not a full file name.
- [x] `PdfLayout` is `public` and owns the naming rules (`pdfStem`, `pdfFileName`, `stripExtensions`, `cleanImageBaseName`). `ImageToPdfEngine` delegates to it.
- [x] `DocumentStorage.unique` appends ` (2)`, ` (3)` … so an existing file is never overwritten.
- [x] Added `project/tests/PdfLayoutTest.java`: page geometry, DPI budget, EXIF orientation and the naming invariants, run by plain `javac` in CI with no Android SDK.
- [x] CI green: run `51435485070` completed/success at `4566c73219` (2026-12-23T20:52Z), all ten steps, none skipped. The earlier `PdfLayout is not public` failure is resolved and proven by the Gradle step passing.
- [x] Debug APK 9,147,739 bytes, attached to the session and available as the `JPTI-Handoff-CI-Debug-APK` artifact.
- [x] Re-ran the revised checklist on the device 2026-12-24. T4-1, T4-2, T4-3 and T5 all OK.

### Two test defects found by CI, both in the test file

- `51433707416` — `portrait cover width fills A4: expected 595.0, got 631.5`. The portrait cover case asserted contain's numbers. A 3000×4000 photo is wider than A4 relative to its height, so cover fills the height and overflows the width: 631.5 × 842, cropped 18.25 pt each side. The layout code was right; the expectation was wrong.
- `51435268215` — `empty fallback still yields .pdf: expected '문서.pdf', got 'Document.pdf'`. The last-resort word comes from `L10n.t("문서", "Document")`, so it is Korean on a Korean phone and English on the plain-Java runner. The test now asserts the shape of the name, never one language's spelling.

Both were confirmed before the fix by porting `PdfLayout` and every assertion in the test file to Python: 228 checks, 0 failures after the corrections.

## v1.4.0 — second pass after the first device run (2026-12-24)

The first device run of the revised checklist reported T4 and T5 as OK. Three defects the user found
by inspection were fixed in the same pass.

- [x] **Naming: the extension test was wrong.** `PdfLayout.stripExtensions` treated any tail of five characters or fewer that was alphanumeric and not all digits as an extension, so `보고서.v2` collapsed to `보고서` and `a.b.c.d.e` to `a.b.c.d`. The test is now a whitelist of the formats this app knows: `pdf, jpg, jpeg, jpe, jfif, png, heic, heif, webp, bmp, gif, tif, tiff, dng, avif`. `보고서.v2`, `보고서.1.2`, `a.b.c.d.e` and `v2.0` now survive; `report.jpg` and `보고서.v2.PNG` still fold. Keeping the fold at all is deliberate — without it, pasting `invoice.pdf` into the field would produce `invoice.pdf.pdf` next to the fixed `.pdf` suffix. Removing the fold entirely stays an option if the user prefers it.
- [x] **Naming: `InputFilter` replaced with `TextWatcher`.** The filter judged each incoming fragment on its own, so typing `.p` and stopping left `.p` in the field. The watcher rewrites the whole field on every change, so a half extension cannot survive.
- [x] **Output folder persistence.** Both output folders are stored in `SharedPreferences` and restored on launch. A stored folder is reused only after `getPersistedUriPermissions()` confirms the write grant is still live; otherwise it is dropped and the user is asked to pick again. The picker opens at the last folder through `EXTRA_INITIAL_URI`.
- [x] **`저장 폴더 열기` button on the PDF → image panel.** Tries `ACTION_VIEW` with the folder MIME type first, then falls back to opening the first image inside the folder, two levels deep because each PDF gets its own subfolder. Reports a plain failure message if neither works.
- [x] CI green: run `51542978522` completed/success at `fcececca6b` (2026-12-24T08:13Z). Debug APK 9,149,535 bytes, sha256 `ca9bbba8e6f401b0f8ad786f74e72544f8762a5eed638652e3c1d43cabf993e0`.
- [x] APK retrieved from the artifact and verified against the dex: `stripKnownExtensions`, `isKnownExtension` and `getPersistedUriPermissions` are present, and so are the four new Korean UI strings. The earlier v1.4.0 APK contains none of them.
- [x] Wrote the sideload install path into `HANDOFF/03_RELEASE_AND_SECURITY.md` and `blog/install-guide-sideload.md`.
- [x] **T7 and T8 are now automated.** `PdfLayoutTest` sweeps 3 page kinds x 8 photo shapes x 3 margins x 2 fits = 144 combinations, asserting that the aspect ratio never distorts, that fit stays inside the printable area, that fill covers it completely, that the fit-to-image page matches the photo ratio, and that the DPI pixel budget rises with DPI and never exceeds `MAX_PIXELS`. CI prints `layout sweep: 144 combinations` and `PdfLayout tests: PASS (1364 checks)`. Those two groups no longer need a device.
- [x] **CI went red for one run, then green.** Run `51566354274` at `3987180eda` failed at step 7 with `PdfLayoutTest.java:250: error: variable cover is already defined in method main(String[])`: `main` already declared `float[] cover` at the top, and the sweep declared `boolean cover` inside the nested loops, which Java rejects. Renamed to `covers` in `1b37cb904e`; run `51577911712` is green (2026-12-24T11:43Z). Only the test file changed, so the published v1.4.0 APK is unaffected.
- [x] **Actions minutes are not a constraint.** This repository is public, so Actions minutes are free and the 2,000-minute monthly allowance does not apply to it. Billing usage API on 2026-12-24: personal account gross $20.99 / discount $21.00 / net $0.00; org `SiwanHyun` gross $12.19 / discount $12.19 / net $0.00; this repository 22 Linux minutes, $0.00 net.
- [ ] Run T6, T9–T13 on the device. T1–T5 are done; T7 and T8 are covered by CI.

## Blocked / waiting
- Device checklist — 27 of 52 left, in seven sessions. See `HANDOFF/DEVICE_TEST_REMAINING_v1.4.0.md`. Nothing here blocks anything else; it is the last gate before the blog post.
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

## Blog draft v1.4.0 — 2026-12-24
- [x] Wrote `blog/naver-post-v1.4.0.md` from scratch: the name change, the image-to-PDF feature, the three fixes from the second pass, and both usage flows.
- [x] Folded the Korean half of `blog/install-guide-sideload.md` into the draft as `## 설치 안내 — 스토어를 거치지 않는 경우`. The English half stays in the guide file; a Naver post does not need it.
- [x] Registered the draft and the guide in the `blog/README.md` file table.
- [x] Decided the distribution path on 2026-12-24: GitHub Releases with a fixed download path, announced through the Naver blog. Google Play is deferred until the registration fee is secured.
- [x] Confirmed the signing identity of the distribution build. The published v1.3.1 APK carries certificate SHA-256 `057c247b…`; the vault upload key is `a25c6526…`. They differ, so the "update over v1.3.1" sentence was removed and replaced with an explicit one-time uninstall notice.
- [x] Replaced the `## 다운로드` section with the fixed path only; the A/B options are gone.
- [ ] Paste the post into the Naver blog and record the date here.

## v1.4.0 release — 2026-12-24
- [x] Added `.github/workflows/build-and-sign-apk.yml` to `sangkukzoa-ctrl/signing-vault`: clones the public source at a pinned commit, runs the unit tests, builds the release APK and AAB, signs both with `keys/pdfimage-upload.p12`, verifies the certificate and uploads the signed files as a run artifact. The key never leaves the vault.
- [x] Ran it against `27a138f9` — run `51564729338`, all 11 steps success.
- [x] Published release `v1.4.0` with `JustPDFandImage-v1.4.0.apk` (8,483,295 B, sha256 `35eaa9f2…`), `.aab`, `-Source.zip` and `SHA256SUMS.txt`.
- [x] Published release `pdfimage-latest` carrying `JustPDFandImage.apk` — the fixed download path. The URL never changes; only the file is replaced on each build.
- [x] Verified every URL returns HTTP 200 and that the fixed APK and the versioned APK hash identically.
- [x] Rebuilt the source archive without the Gradle `build/` outputs (the workflow's first archive was 65.9 MB because it swept `app/build`; the published one is 232,605 B).
- [x] Updated `blog/naver-post-v1.4.0.md`, `blog/README.md`, `blog/install-guide-sideload.md`, `STATE.json` and this file.
- [ ] Run T6–T13 of `HANDOFF/DEVICE_TEST_v1.4.0.md` against the published APK.
- [ ] T14 (in-place update) is now runnable: install v1.4.0 over v1.3.1 and confirm it is refused, then confirm v1.4.1-over-v1.4.0 would be accepted. The refusal half is testable today.

## Release process from v1.4.0 onward
1. Land the code on `main` and confirm the nonpublishing CI is green.
2. Run the vault workflow `Build and sign an Android release` with the new `version` and the `main` commit SHA.
3. Download the `signed-release` artifact, drop the Gradle `build/` outputs from the source archive, recompute `SHA256SUMS.txt`.
4. Create the versioned release and upload the four assets.
5. Replace the assets on `pdfimage-latest` with the same APK under the fixed name `JustPDFandImage.apk`.
6. Update `STATE.json`, `TASKS.md` and the blog post.
