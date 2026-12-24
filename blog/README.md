# blog/ — 배포 채널 게시글 보관소

네이버 블로그에 게시한 글을 저장소에서 관리한다. 게시글은 앱의 공식 배포 안내 역할을 하므로,
저장소 주소나 릴리스 자산 이름이 바뀌면 게시글도 함께 갱신해야 한다.

## 파일 규칙

| 파일 | 역할 |
|---|---|
| `naver-post-v1.3.1-original.md` | 게시 당시 원문. **수정하지 않는다.** |
| `naver-post-v1.3.1.md` | v1.3.1 게시·배포 판본. 링크 갱신 등 실제 수정은 이 파일에만 한다. |
| `naver-post-v1.4.0.md` | v1.4.0 초안. **아직 게시하지 않았다.** 배포 경로(A안 Play / B안 GitHub 릴리스)를 정한 뒤 `## 다운로드` 절을 교체해야 한다. |
| `install-guide-sideload.md` | 스토어를 거치지 않는 APK의 설치 안내 블록. 게시글·릴리스 노트·README에 그대로 붙여 쓴다. |

원문을 따로 두는 이유는, 나중에 "원래 뭐라고 썼는지"를 확인하거나 문구를 되돌릴 때
기준점이 필요하기 때문이다. 새 버전을 게시하면 `naver-post-v1.4.0.md`처럼 파일을 새로 만들고
직전 판본은 그대로 남긴다. 덮어쓰지 않는다.

`naver-post-v1.4.0.md`는 **초안 상태**다. 파일 맨 위에 게시 전 결정해야 할 항목을 적어 두었고,
`## 다운로드` 절에는 A안(Google Play)과 B안(GitHub 릴리스)이 나란히 들어 있다. 하나를 골라
그 절을 통째로 교체하기 전에는 게시하지 않는다.

## 링크 규칙

게시글의 링크는 전부 이 저장소를 가리킨다. 옛 `sangkukzoa-ctrl/assets` 주소는
`assets-human-only`로 개명되어 리다이렉트로만 열리므로 쓰지 않는다.

- 릴리스 페이지: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/tag/<tag>`
- 자산 직링크: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/releases/download/<tag>/<asset>`
- 버그 제보: `https://github.com/sangkukzoa-ctrl/JustPDFtoImage/issues`

## 게시 전 확인

1. 링크를 실제로 눌러 파일이 내려받히는지 확인한다.
2. 본문의 버전 표기(`버전: 1.3.1`)가 실제 릴리스 태그와 일치하는지 확인한다.
3. 배포 방식 설명이 현재 정책과 맞는지 확인한다.
