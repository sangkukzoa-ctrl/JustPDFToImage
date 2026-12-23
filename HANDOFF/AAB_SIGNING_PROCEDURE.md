# v1.4.0 AAB 서명·업로드 절차

대상: **Just PDF & Image** v1.4.0 (versionCode 6, `com.hsiwan.pdfimage`)
작성: 2026-12-24
상태: **설계 완료, 미실행** — 플레이 개인 개발자 등록비 확보가 선행 조건
전제: 이 문서의 모든 조작은 GitHub 웹 화면과 플레이 콘솔에서 클릭으로 끝난다. 로컬에 JDK나 Android SDK를 설치하지 않는다.

---

## 0. 먼저 정정 — 앞선 결정 하나의 입력이 바뀌었다

기존 결정은 이랬다.

> AAB 서명은 소스 재빌드 대신 이미 공개된 릴리스 AAB의 서명 블록만 교체하는 방식으로 한다. 페이로드가 배포·검증된 것과 동일하게 유지되기 때문이다.

이 결정이 겨냥한 것은 **v1.3.1 페이로드를 새 업로드 키로 다시 서명하는 일**이었다. 그때는 플레이 첫 업로드가 v1.3.1이 될 예정이었다.

그런데 v1.4.0이 생겼다. v1.4.0은 v1.3.1에 없는 코드(이미지→PDF)를 담아야 한다. 서명 블록만 바꾸면 페이로드는 v1.3.1 그대로이므로 **v1.4.0이 나오지 않는다.** 따라서 v1.4.0의 AAB는 소스에서 새로 빌드해야 한다.

잃는 것은 없다. 서명 블록 교체에서 실제로 하던 일은 "기존 서명 파일을 지우고 업로드 키로 다시 서명한다"였고, 미서명 AAB에서는 **지우기 단계가 필요 없을 뿐 서명 단계는 완전히 같다.** 절차는 그대로 쓰이고 입력만 달라진다.

"페이로드가 검증된 것과 동일하게 유지된다"는 이점은 다른 방식으로 확보한다. CI가 `bundleRelease`로 컴파일을 검증하고(이미 통과), 서명 후 AAB의 SHA-256과 인증서 지문을 로그에 남긴다.

v1.3.1 AAB는 릴리스 자산으로 그대로 남아 있다. 필요해지면 같은 방식으로 재서명할 수 있으나, 지금은 필요 없다.

---

## 1. 확정된 사실

| 항목 | 내용 |
|---|---|
| Play App Signing | Google이 **앱 서명 키**를 보관하고 재서명한다. 업로드 키는 인증 수단일 뿐이다 |
| 업로드 키 개수 | **앱당 정확히 1개.** 버전마다 만들지 않는다 |
| 키 보관 위치 | 비공개 보관 저장소에만. 이 리포·릴리스 자산·워크플로 로그·채팅에 남기지 않는다 |
| v1.3.0 개인키 | 회수하지 않는다. 탐색은 2026-12-15 종료됐다 |
| GitHub 설치자 | 플레이판으로 옮길 때 **1회 재설치**가 필요하다. 정상 업데이트로 설명하지 않는다 |
| GitHub 릴리스 | v1.3.1에서 동결. v1.4.0은 플레이 첫 업로드다 |

---

## 2. 절차

### 1단계 — 비밀번호를 정해 보관한다

키스토어 비밀번호로 쓸 문자열을 하나 정한다. 20자 이상이면 충분하다. 문장 하나를 그대로 써도 된다.

정한 비밀번호는 **비공개 보관 저장소(`signing-vault`)에 적어 둔다.** 이 리포에는 절대 쓰지 않는다.

### 2단계 — GitHub에 시크릿을 등록한다

리포 → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**

| 이름 | 값 |
|---|---|
| `PLAY_KEYSTORE_PASSWORD` | 1단계에서 정한 비밀번호 |

`PLAY_KEYSTORE_BASE64` 는 3단계가 끝난 뒤에 등록한다. 시크릿 값은 등록 후 다시 볼 수 없으므로, 넣기 전에 보관 저장소에 먼저 적는다.

### 3단계 — 업로드 키를 한 번만 생성한다

아래 워크플로를 `.github/workflows/play-upload-keygen.yml` 로 추가하고, Actions 화면에서 **Run workflow** 를 한 번 누른다.

```yaml
name: Play upload key (one-shot, run once)

on:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  keygen:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Generate the upload key
        env:
          STORE_PASS: ${{ secrets.PLAY_KEYSTORE_PASSWORD }}
        run: |
          set -euo pipefail
          test -n "$STORE_PASS"
          keytool -genkeypair \
            -keystore upload.jks \
            -alias upload \
            -keyalg RSA -keysize 4096 -validity 10000 \
            -storepass "$STORE_PASS" -keypass "$STORE_PASS" \
            -dname "CN=2bornot, OU=Android, O=2bornot, L=Seoul, C=KR"
          keytool -list -v -keystore upload.jks -storepass "$STORE_PASS" \
            | grep -E 'Alias name|SHA256:'
          base64 -w0 upload.jks > upload.jks.b64

      - name: Hand the key over once
        uses: actions/upload-artifact@v4
        with:
          name: play-upload-keystore-DELETE-AFTER-DOWNLOAD
          path: upload.jks.b64
          retention-days: 1
```

끝나면 이렇게 한다.

1. 로그에서 `Alias name: upload` 와 `SHA256:` 지문을 확인하고 **지문을 적어 둔다.** 4단계에서 대조한다.
2. **Artifacts** 에서 `play-upload-keystore-DELETE-AFTER-DOWNLOAD` 를 내려받고 압축을 푼다. `upload.jks.b64` 하나가 나온다.
3. 그 파일 내용 **전체**를 복사해 `PLAY_KEYSTORE_BASE64` 시크릿으로 등록한다. 한 줄짜리 긴 문자열이다.
4. 같은 파일을 비공개 보관 저장소에 보관한다.
5. GitHub의 아티팩트를 **직접 삭제**한다. 보관 기간이 1일이지만 기다리지 않는다.
6. **이 워크플로를 두 번 돌리지 않는다.** 두 번 돌리면 키가 둘이 되어 어느 쪽이 진짜인지 알 수 없게 된다.

### 4단계 — AAB를 빌드하고 서명한다

아래 워크플로를 `.github/workflows/play-aab.yml` 로 추가하고 **Run workflow** 를 누른다.

```yaml
name: Play AAB (build, sign, verify)

on:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  bundle:
    runs-on: ubuntu-latest
    timeout-minutes: 40
    steps:
      - uses: actions/checkout@v4

      - name: Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Android SDK API 36
        shell: bash
        run: |
          set -euo pipefail
          SDKMANAGER="$(find "$ANDROID_HOME/cmdline-tools" -type f -name sdkmanager -print -quit)"
          test -n "$SDKMANAGER"
          "$SDKMANAGER" --sdk_root="$ANDROID_HOME" 'platforms;android-36' 'build-tools;36.0.0'

      - name: Gradle 8.11.1
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.11.1'

      - name: Build the unsigned AAB
        shell: bash
        run: |
          set -euo pipefail
          gradle --no-daemon -p project :app:bundleRelease
          AAB=project/app/build/outputs/bundle/release/app-release.aab
          test -s "$AAB"
          if unzip -l "$AAB" | grep -qE 'META-INF/[^/]+\.(RSA|DSA|EC)$'; then
            echo "::error::the AAB is already signed; signing it again would break it"
            exit 1
          fi

      - name: Sign with the upload key
        shell: bash
        env:
          KS_B64: ${{ secrets.PLAY_KEYSTORE_BASE64 }}
          KS_PASS: ${{ secrets.PLAY_KEYSTORE_PASSWORD }}
        run: |
          set -euo pipefail
          test -n "$KS_B64"
          printf '%s' "$KS_B64" | base64 -d > "$RUNNER_TEMP/upload.jks"
          jarsigner \
            -keystore "$RUNNER_TEMP/upload.jks" \
            -storepass "$KS_PASS" \
            -sigalg SHA256withRSA -digestalg SHA-256 \
            project/app/build/outputs/bundle/release/app-release.aab upload
          rm -f "$RUNNER_TEMP/upload.jks"

      - name: Verify the signature
        shell: bash
        run: |
          set -euo pipefail
          AAB=project/app/build/outputs/bundle/release/app-release.aab
          jarsigner -verify "$AAB" | tee /tmp/verify.txt
          grep -q 'jar verified' /tmp/verify.txt
          keytool -printcert -jarfile "$AAB" | grep -E 'Owner:|SHA256:'
          sha256sum "$AAB"

      - name: Upload the signed AAB
        uses: actions/upload-artifact@v4
        with:
          name: JustPDFImage-v1.4.0-signed-aab
          path: project/app/build/outputs/bundle/release/app-release.aab
          if-no-files-found: error
```

로그에서 세 가지를 확인한다.

1. `jar verified`
2. `Owner: CN=2bornot, OU=Android, O=2bornot, L=Seoul, C=KR`
3. `SHA256:` 지문이 3단계에서 적어 둔 것과 **같다**

그다음 **Artifacts** 에서 `JustPDFImage-v1.4.0-signed-aab` 를 내려받는다.

### 5단계 — 플레이 콘솔에 올린다

1. Play Console → **앱 만들기**
2. 앱 이름 `Just PDF & Image`, 기본 언어 **한국어**, 앱, **무료**
3. **Play App Signing** 사용(신규 앱 기본값). 여기서 Google이 앱 서명 키를 만든다.
4. 왼쪽 **테스트 → 비공개 테스트** → **새 버전 만들기**
5. 4단계에서 받은 AAB를 업로드한다
6. 거부되면 사유가 그대로 나온다. 아래 표에 해당하는지 먼저 본다

| 거부 사유 | 뜻 | 대응 |
|---|---|---|
| `Version code 6 has already been used` | 같은 versionCode가 이미 올라감 | `app/build.gradle`의 versionCode를 올려 4단계부터 다시 |
| `App bundle was not signed` | jarsigner 단계가 건너뛰어짐 | 로그에서 `jar verified`가 있었는지 확인 |
| `Your app does not target the required API level` | targetSdk 미달 | 현재 36이므로 해당 없음. 그래도 나오면 콘솔 공지를 확인 |
| `Upload failed: the certificate does not match` | 다른 키로 서명됨 | 3단계 지문과 로그 지문을 대조 |

### 6단계 — 업로드 후 확인

| 확인 | 어디서 | 기대 |
|---|---|---|
| 패키지명 | 콘솔 앱 정보 | `com.hsiwan.pdfimage` |
| versionCode | 콘솔 버전 목록 | `6` |
| versionName | 콘솔 버전 목록 | `1.4.0` |
| 앱 서명 인증서 | 콘솔 → 설정 → 앱 무결성 | 업로드 인증서와 **다른** 지문. 정상이다 |
| 비공개 테스트 요건 | 콘솔 대시보드 | 신규 개인 계정은 테스터 12명 · 14일 |

앱 서명 인증서 지문이 업로드 인증서와 다른 것은 고장이 아니다. Google이 자기 키로 다시 서명하기 때문이다.

---

## 3. 하지 말 것

- 키스토어 파일이나 그 base64를 이 리포, 릴리스 자산, 아티팩트, 채팅에 남기지 않는다.
- 비밀번호를 `workflow_dispatch` **입력값**으로 받지 않는다. 입력값은 run 페이지에 그대로 남는다. 반드시 **secrets**로 받는다.
- `bundleRelease`에 `signingConfig`를 직접 넣지 않는다. 서명은 `jarsigner` 한 곳에서만 한다. 두 곳에서 서명하면 이중 서명으로 깨진다.
- 이미 서명된 AAB를 다시 서명하지 않는다. 4단계 워크플로가 먼저 검사해 막는다.
- 3단계 워크플로를 두 번 돌리지 않는다.
- GitHub 릴리스에 v1.4.0 APK나 AAB를 올리지 않는다. 릴리스는 v1.3.1에서 동결이다.

---

## 4. 실패했을 때

| 증상 | 원인 | 대응 |
|---|---|---|
| `jarsigner: attempt to rename ... failed` | 이미 서명된 AAB | 4단계 검사 단계가 잡아야 정상. 잡히면 검사 정규식을 확인 |
| `Alias <upload> does not exist` | 별칭 오타 | 별칭은 `upload` 고정 |
| `Failed to read key from keystore` | 비밀번호 불일치 | 시크릿 두 개가 같은 값인지 확인 |
| `keytool error: java.io.IOException: keystore password was incorrect` | base64가 잘려 들어감 | 파일 내용 전체를 다시 복사 |
| 업로드 키를 잃어버림 | — | 콘솔에서 **업로드 키 재설정**을 요청한다. 앱 서명 키와 달리 복구 절차가 있다. 며칠 걸린다 |

업로드 키를 잃어도 앱을 새로 만들어야 하는 것은 아니다. 앱 서명 키를 잃으면 그때는 새 앱이다. 그래서 키 보관은 업로드 키보다 **앱 서명 키 쪽이 더 중요**하고, 그쪽은 Google이 보관한다.

---

## 5. 이 문서를 실행에 옮기는 시점

두 워크플로는 **등록비가 확보된 뒤에** 리포에 추가한다. 지금 넣지 않는 이유는 두 가지다.

1. 시크릿이 없는 상태에서 실수로 실행되면 실패 로그만 쌓인다.
2. 3단계 키 생성은 **한 번만** 돌아야 하는데, 미리 넣어 두면 누가 눌러도 키가 하나 더 생긴다.

등록비가 확보되면 이 문서의 YAML 두 개를 그대로 파일로 추가하고 3단계부터 순서대로 진행한다.
