# blog/ — 배포 채널 게시글 보관소

네이버 블로그에 게시한 글을 저장소에서 관리한다. 게시글은 앱의 공식 배포 안내 역할을 하므로,
저장소 주소나 릴리스 자산 이름이 바뀌면 게시글도 함께 갱신해야 한다.

## 파일 규칙

| 파일 | 역할 |
|---|---|
| `naver-post-v1.3.1-original.md` | 게시 당시 원문. **수정하지 않는다.** |
| `naver-post-v1.3.1.md` | 현재 게시·배포에 쓰는 판본. 링크 갱신 등 실제 수정은 이 파일에만 한다. |

원문을 따로 두는 이유는, 나중에 "원래 뭐라고 썼는지"를 확인하거나 문구를 되돌릴 때
기준점이 필요하기 때문이다. 새 버전을 게시하면 `naver-post-v1.4.0.md`처럼 파일을 새로 만들고
직전 판본은 그대로 남긴다. 덮어쓰지 않는다.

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
