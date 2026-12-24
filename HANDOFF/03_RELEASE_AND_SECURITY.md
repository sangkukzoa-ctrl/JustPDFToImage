# Releases, update signing, privacy, and distribution

## Exact confirmed public release
Just PDF to Image v1.3.1 — by 2bornot (KR/EN).
Published 2026-11-06 UTC; public and latest at time of handoff.
Release: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/tag/v1.3.1
APK: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/download/v1.3.1/JustPDFtoImage-v1.3.1.apk
AAB: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/download/v1.3.1/JustPDFtoImage-v1.3.1.aab
Source ZIP: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/download/v1.3.1/JustPDFtoImage-v1.3.1-Source.zip
Checksums: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/download/v1.3.1/SHA256SUMS.txt
Historical v1.3.1 release Actions run (legacy repository): https://github.com/sangkukzoa-ctrl/assets/actions/runs/42159936750

Published names/title:
- Just PDF to Image (same KO/EN), author "2bornot"
- Official Android package/applicationId "com.hsiwan.pdfimage"
- versionName 1.3.1, versionCode 5
- Android 8.0+ supported (minSdk 26)
- Licensed MIT app code; PDFBox-Android under Apache 2.0

## Signing and update compatibility — highest priority
v1.3.1 release was signed with the original v1.3.0 production identity. This is why v1.3.0 signed-release users can install the v1.3.1 APK in place. Older v1.2.0 DEBUG APK uses a different certificate and is not update-compatible.

**Private keystore is NOT stored in this source bundle or public GitHub repository.** It was backed up privately in the original ChatGPT workflow; no signing key, private password, or key backup has been included in this handoff. The user retains custody of the private backup.

Decision 2026-12-15 — the old v1.3.0 key is not being recovered and the search for it is closed:
- Google Play App Signing holds and re-signs the app signing key. The upload key is only an authentication credential, so a new upload key is created and registered instead of hunting for the old one.
- There is exactly **one upload key per app**, never one per version. It is stored only in the private signing vault repository — never in this repository, a release asset, a workflow log, or a chat message.
- The Play AAB is produced by replacing the signature block of the already-published v1.3.1 AAB rather than rebuilding from source, so the payload stays byte-identical to the verified release.
- Because the Play lineage starts from a new key, a user who installed the GitHub v1.3.1 APK must uninstall and reinstall once when moving to the Play build. Never describe that as a normal in-place update.

Never generate a fresh signing key and then claim existing users can update. Verify the actual signing certificate fingerprint of an outgoing APK against the published v1.3.1 with `apksigner verify --print-certs` when available.

The old one-shot workflows `.github/workflows/pdfimage-release.yml` (v1.3.0) and `.github/workflows/pdfimage-release-v131.yml` (v1.3.1) are historical records only: they are pinned to deleted branches, use an ephemeral encrypted key-transfer mechanism and deliberately refuse to overwrite an existing release. They must NOT be rerun as the future release process without careful revision. Never republish or overwrite a historical release without an explicit user request.

## Distribution
- **Google Play is the primary channel** (decision 2026-12-15). GitHub Releases are **frozen at v1.3.1**; no further GitHub releases are planned.
- The `v1.3.1` and `v1.3.0` releases that used to sit in `sangkukzoa-ctrl/assets-human-only` were deleted on 2026-12-16, after the Naver blog links were repointed here. Old `assets-human-only` release URLs now return 404 by design; that is not a regression.
- Korean promotion: Naver Blog.
- Samsung Galaxy Store: eligibility restrictions in the user's account; the user declined further pursuit. Do not resurrect store registration tasks without a NEW explicit request.
- APK is for side-loading/website download. AAB is for store submission and cannot directly be installed as an ordinary APK.
- Android sideload/Play Protect/OEM security warnings may appear even for correctly signed APK; never promise no warning.

### Sideload install path — observed on the device 2026-12-24

The exact sequence a user sees when installing an APK that has never been through Play. Recorded from the user's own screenshots; use these labels verbatim in any distribution text.

1. `출처를 알 수 없는 앱 설치` — "승인된 스토어에서 다운로드하지 않은 앱을 설치할 경우 개인정보가 유출되거나 내 데이터가 손실되는 등 보안 상의 문제가 발생할 수 있습니다." → `무시하고 설치` / `설치 안 함`
2. `Google Play 프로텍트 — 기기 보호를 위해 앱 차단됨` — "Play 프로텍트에서 이 개발자의 앱을 검사한 적이 없으며, 위험할 수 있습니다." → `세부정보 더보기` / `확인`
3. Expanded detail — "이 앱을 설치하면 기기가 위험에 노출될 수 있습니다. Play 프로텍트에 관해 자세히 알아보세요." → `무시하고 설치하기` / `확인`

Three confirmations are required, and the middle one is the one users abandon: `확인` cancels the install, so the correct button is `세부정보 더보기`.

Screen 2 states the reason directly — the developer's apps have never been scanned, which is what an app with no Play listing looks like. It is not a finding against this app. Whether the number of steps grew compared with earlier Android releases was **not** verified; do not claim that it did. What is verified is the three-screen path above.

Reusable Korean/English install block: `blog/install-guide-sideload.md`. Paste it into the Naver post, the release notes and the README download section whenever an APK is distributed outside Play. Once the app is live on Play this block can be dropped.

## Privacy and permissions
- AndroidManifest.xml has no android.permission.INTERNET; no broad MANAGE_EXTERNAL_STORAGE.
- Android's SAF file and folder pickers handle user-selected input and destination.
- No login, ad/tracker SDK, file upload, analytics, quotas or monetization in project.
- Source data never leaves device through app-owned remote infrastructure.
- Use/docs privacy text under project/docs/PRIVACY_EN_KO.md and docs/privacy-policy.html. These are content, not proof of an externally published privacy URL.
- Do not include user-submitted business documents or customer paperwork as test fixtures in public source.

## Branch and release discipline for future user-requested changes
1. Read current HANDOFF/STATE.json, TASKS.md and official release assets.
2. Implement the requested change in an isolated source branch off `main`, preserving appId and locale behavior.
3. Test unit cases and CI; inspect compiled APK/AAB.
4. Provide the user a precise change summary and version bump proposal.
5. When the user explicitly authorizes a Play upload, build the AAB, sign it with the upload key from the private vault, and verify the certificate.
6. Verify direct download URLs and the Play Console upload result before telling the user a release is live.
7. Update state/Tasks/changelog to record actual outcomes; don't invent success.
