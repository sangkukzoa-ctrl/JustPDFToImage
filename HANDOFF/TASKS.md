# TASKS — 2026-11-26, updated 2026-12-16 (blog)

## Approved active tasks
**NONE.** The user explicitly requested **handoff only**. No new implementation, bug fix, CI run, app store registration, new tag, or release has been assigned.

## Completed handoff (documentation, not app development)
- [x] Verified latest public release v1.3.1 and its signed APK, signed AAB, source ZIP, and GitHub Actions success.
- [x] Preserved product identity "Just PDF to Image" and developer "2bornot", KO+EN.
- [x] Created isolated handoff branch without changing assets/main.
- [x] Downloaded official v1.3.1 source ZIP in GitHub Actions, SHA-256 verified and restored original Java/Gradle source under project/.
- [x] Added nonpublishing handoff CI workflow for future approved development.
- [x] Wrote handoff documents and ready-to-paste starter prompt for ordinary ChatLLM/DeepSeek Flash 4.1.
- [ ] Optional step pending no user action: successor model verifies actual GitHub connector permissions inside their own Chat LLM conversation (cannot be preverified here).

## Repository migration — 2026-12-15
- [x] Moved the app out of the shared `sangkukzoa-ctrl/assets` repository into the dedicated `sangkukzoa-ctrl/JustPDFToImage`.
- [x] Copied the `v1.3.1` and `v1.3.0` releases; all 8 asset SHA-256 digests match the originals.
- [x] Kept both releases in `assets-human-only` so existing Naver blog links keep resolving.
- [x] Flattened the source to `project/` on `main`; the `pdfimage-handoff/2026-11-26` branch no longer exists.
- [x] Rewrote every handoff document that still pointed at `sangkukzoa-ctrl/assets`.
- [x] Repointed `.github/workflows/pdfimage-handoff-ci.yml` from the deleted handoff branch to `main` so the nonpublishing CI can actually run.
- [x] Recorded the Play-first distribution decision and the new per-app upload key policy in `03_RELEASE_AND_SECURITY.md` and `STATE.json`.
- [x] Confirmed the first nonpublishing CI run in the dedicated repository: run `49571017937` completed/success on `main` at `5a608ebde0` (2026-12-15T15:07:08Z). The build environment is live; the "CI result pending" item is closed.
- [x] Confirmed with the migration session that `v1.3.0`/`v1.3.1` left in `assets-human-only` are intentional Naver-blog link preservation, not migration omission. Delete them only after the blog links point at this repository.
- [x] Stored the Naver blog post in `blog/`: the original is preserved verbatim in `naver-post-v1.3.1-original.md`, and `naver-post-v1.3.1.md` carries the same text with only the three links repointed to this repository. All four links return HTTP 200 (verified 2026-12-16).
- [x] The user pasted the updated post into the Naver blog (confirmed 2026-12-16). The link-preservation condition is satisfied.

## Migration closure — 2026-12-16
- [x] Re-verified all 8 release assets (4 in `v1.3.1`, 4 in `v1.3.0`) by sha256 digest and byte size between `assets-human-only` and this repository. 8/8 identical, so deletion could not lose a byte.
- [x] Deleted release `v1.3.1` (id 436087857) and release `v1.3.0` (id 435513786) from `sangkukzoa-ctrl/assets-human-only`.
- [x] Deleted tag `v1.3.1` and tag `v1.3.0` from the same repository.
- [x] Verified the removal: both release endpoints return 404, `git/matching-refs/tags/v1.3` returns `[]`, none of the 89 remaining refs mentions this app, no branch remains, and `main` carries no app file.
- [x] Verified the destination survived the deletion: the release page, the v1.3.1 APK and the v1.3.0 APK in this repository all return HTTP 200.
- [x] Migration is closed. Zero JustPDFtoImage residue remains in `assets-human-only`; the 28 releases and 23 tags still there belong to ChatLens, RGB Blocks, Image Order and SymPad and are outside this session's scope.

## Known stale artifacts (intentional, do not treat as current)
- `HANDOFF/JustPDFtoImage_ChatLLM_Handoff_20261126.zip` is the 2026-11-26 snapshot of these documents. The live files in `HANDOFF/` are authoritative.
- `.github/workflows/pdfimage-release.yml` and `pdfimage-release-v131.yml` are historical records pinned to deleted branches. They refuse to overwrite an existing release.
- `.github/workflows/pdfimage-handoff-export.yml` and `pdfimage-handoff-materialize.yml` are one-shot historical tools pinned to the deleted handoff branch.

## Session startup acceptance
The next model should confirm repo/branch and project source are readable, compare current version to v1.3.1, and report **ready with no work pending**. It should not silently initiate any tasks.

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
- No rebuilding just because the handoff occurred.
- No production signing key upload to source control, ChatLLM attachments, logs, or artifact.
- No APK publication based only on compile success.
