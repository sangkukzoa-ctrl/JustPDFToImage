# 설치 안내 — 스토어를 거치지 않는 APK (사이드로드)

> 이 문서는 Just PDF & Image 배포 시 블로그·릴리스 노트·README에 그대로 붙여 쓸 수 있는 설치 안내 블록이다.
> 2026-12-24, 사용자 기기에서 실제로 확인한 화면 순서를 근거로 썼다. 기기·안드로이드 버전에 따라 버튼 이름은 조금씩 다를 수 있다.

## 왜 경고가 뜨는가

이 앱은 아직 Google Play에 등록되지 않았다. Play 프로텍트는 등록된 개발자의 앱을 미리 검사해 두는데, 등록 이력이 없는 개발자의 APK는 검사 대상이 아니라서 "검사한 적이 없으며 위험할 수 있습니다"로 분류된다. 악성 코드가 발견되어서가 아니라 **검사 기록이 없어서** 나오는 경고다.

## 설치 순서 (세 번 확인)

**1단계 — `출처를 알 수 없는 앱 설치`**

"승인된 스토어에서 다운로드하지 않은 앱을 설치할 경우 개인정보가 유출되거나 내 데이터가 손실되는 등 보안 상의 문제가 발생할 수 있습니다."

→ **`무시하고 설치`** 를 누른다.

**2단계 — `Google Play 프로텍트 · 기기 보호를 위해 앱 차단됨`**

"Play 프로텍트에서 이 개발자의 앱을 검사한 적이 없으며, 위험할 수 있습니다."

→ **`세부정보 더보기`** 를 누른다. 여기서 `확인`을 누르면 설치가 취소된다. 대부분 이 지점에서 포기한다.

**3단계 — 세부정보가 펼쳐진 화면**

"이 앱을 설치하면 기기가 위험에 노출될 수 있습니다. Play 프로텍트에 관해 자세히 알아보세요."

→ **`무시하고 설치하기`** 를 누른다. 이 버튼을 눌러야 설치가 진행된다.

세 화면의 공통점은 **경고를 없애는 버튼이 아니라 "무시" 계열 버튼을 찾아 눌러야 한다**는 것이다.

## 설치가 막힐 때

- `설치` 버튼이 회색으로 비활성: 설정 → 앱 → 특수 접근 → **출처를 알 수 없는 앱 설치**에서 APK를 연 앱(브라우저·파일 관리자·카카오톡)에 권한을 준다.
- **v1.3.1이 설치되어 있다면 삭제 후 설치해야 한다.** v1.4.0은 서명 인증서가 v1.3.1 APK와 다르다. 앱을 삭제해도 저장 폴더에 이미 만들어 둔 변환 결과물은 지워지지 않는다. 이번 한 번만 해당되고, 이후 버전은 그대로 업데이트된다.
- 나중에 Google Play에 등록되면 이 경고 자체가 사라진다. 그때 이 문서는 배포문에서 빼면 된다.

## English

This app is not on Google Play yet, so Play Protect has never scanned it. That is why Android shows a warning — not because anything malicious was found.

To install, tap **Install anyway** on the "unknown source" screen, then **More details** on the Play Protect block screen, then **Install anyway** again. Three confirmations in total. Button labels vary slightly by manufacturer and Android version; look for the "ignore / install anyway" option rather than the "OK" one.

If the Install button is greyed out, allow your browser or file manager under Settings → Apps → Special access → Install unknown apps. v1.4.0 is signed with a different certificate than the published v1.3.1 APK, so uninstall v1.3.1 before installing v1.4.0. Your converted files in the output folder are not removed. This happens once; later versions update in place.
