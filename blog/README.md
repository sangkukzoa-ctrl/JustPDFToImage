# blog/ — 배포 채널 게시글 보관소

네이버 블로그에 게시한 글을 저장소에서 관리한다. 게시글은 앱의 공식 배포 안내 역할을 하므로,
저장소 주소나 릴리스 자산 이름이 바뀌면 게시글도 함께 갱신해야 한다.

## 파일 규칙

| 파일 | 역할 |
|---|---|
| `naver-post-v1.3.1-original.md` | 게시 당시 원문. **수정하지 않는다.** |
| `naver-post-v1.3.1.md` | v1.3.1 게시·배포 판본. 링크 갱신 등 실제 수정은 이 파일에만 한다. |
| `naver-post-v1.4.0.md` | v1.4.0 게시본. 2026-12-24 GitHub 릴리스 공개에 맞춰 고정 다운로드 경로로 확정했다. |
| `naver-post-v1.4.1.md` | v1.4.1 게시본. 2026-12-27 GitHub 릴리스 공개에 맞춰 갱신했다. "다시 묻지 않기"를 되돌리는 길게 누르기 경로를 본문에 설명으로 넣었다. |
| `naver-post-v1.4.1.txt` | 위 게시본의 **순수 텍스트 판본**. 네이버 에디터에 그대로 붙여넣는 용도다. |
| `install-guide-sideload.md` | 스토어를 거치지 않는 APK의 설치 안내 블록. 게시글·릴리스 노트·README에 그대로 붙여 쓴다. |

원문을 따로 두는 이유는, 나중에 "원래 뭐라고 썼는지"를 확인하거나 문구를 되돌릴 때
기준점이 필요하기 때문이다. 새 버전을 게시하면 `naver-post-v1.4.0.md`처럼 파일을 새로 만들고
직전 판본은 그대로 남긴다. 덮어쓰지 않는다.

`naver-post-v1.4.0.md`는 **게시본**이다. 2026-12-24에 v1.4.0을 GitHub 릴리스로 공개하면서
`## 다운로드` 절을 고정 경로 하나로 확정했다. A/B 선택지와 "v1.3.1 위에 업데이트할 수 있다"는
문장은 삭제했다. 후자는 사실이 아니었다. 공개된 v1.3.1 APK와 v1.4.0의 서명 인증서가 다르기 때문이다.

`naver-post-v1.4.1.md`는 **게시본**이다. 2026-12-27에 v1.4.1을 GitHub 릴리스로 공개하면서
버전 표기·SHA-256·업그레이드 안내를 v1.4.1 기준으로 고쳤다. v1.4.1은 v1.4.0과 같은 인증서로
서명했으므로 v1.4.0 사용자는 덮어쓰기로 업데이트되고, v1.3.1 이하에서 올라오는 경우에만
삭제 후 재설치가 필요하다. 화면에 드러나지 않는 "다시 묻지 않기" 해제 경로(추가 버튼 길게
누르기)는 UI를 바꾸는 대신 본문 설명으로 풀었다.

## 순수 텍스트 판본

네이버 블로그 에디터는 마크다운을 해석하지 않는다. `#`, `**`, 표 파이프가 그대로 글자로
보이므로 게시용으로는 마크다운을 걷어낸 `naver-post-v1.4.1.txt`를 쓴다.

- 제목은 `■`, 소제목은 `▶`로 표기한다.
- 표는 `- 항목: 값` 목록으로 편다.
- 화면 버튼·메뉴 이름처럼 눌러야 하는 대상은 `[이름]`으로 감싼다.
- 리포 관리용 머리말(서명 지문, 배포 방식 메모)은 게시본에 넣지 않는다.
- 해시태그는 본문 끝에 남겨 두었다. 네이버 태그 입력란에 옮겨 넣으면 된다.

## 고정 다운로드 경로

블로그와 외부에 안내하는 주소는 버전마다 바뀌지 않는다.

`https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/download/pdfimage-latest/JustPDFandImage.apk`

`pdfimage-latest` 태그의 릴리스에 붙은 `JustPDFandImage.apk`를 새 빌드로 교체하면 주소는 그대로다.
버전이 박힌 파일과 릴리스 노트는 `v1.4.0`처럼 별도 태그로 남겨 영구 보관한다.

## 링크 규칙

게시글의 링크는 전부 이 저장소를 가리킨다. 옛 `sangkukzoa-ctrl/assets` 주소는
`assets-human-only`로 개명되어 리다이렉트로만 열리므로 쓰지 않는다.

- 고정 다운로드: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/download/pdfimage-latest/JustPDFandImage.apk`
- 릴리스 페이지: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/tag/<tag>`
- 자산 직링크: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/download/<tag>/<asset>`
- 버그 제보: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/issues`

## 게시 전 확인

1. 링크를 실제로 눌러 파일이 내려받히는지 확인한다.
2. 본문의 버전 표기(`버전: 1.3.1`)가 실제 릴리스 태그와 일치하는지 확인한다.
3. 배포 방식 설명이 현재 정책과 맞는지 확인한다.
