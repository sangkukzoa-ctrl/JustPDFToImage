# Copy/paste starting prompt for DeepSeek Flash 4.1 in ordinary Chat LLM

아래의 저장소는 Android 앱 Just PDF to Image (개발자 2bornot)의 실제 인수인계 환경이다.

https://github.com/sangkukzoa-ctrl/JustPDFToImage

원본 앱 소스는 project/ 디렉터리, 인수인계 문서는 HANDOFF/ 디렉터리에 있으며 브랜치는 main 하나뿐이다.
HANDOFF/00_START_HERE.md -> STATE.json -> TASKS.md -> 01~05 문서를 먼저 읽고, 실제 Java/Gradle 파일을 직접 열어 원본 소스를 확인하라.
GitHub 정식 공개 v1.3.1: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/tag/v1.3.1
전체 소스 ZIP: https://github.com/sangkukzoa-ctrl/JustPDFToImage/releases/download/v1.3.1/JustPDFtoImage-v1.3.1-Source.zip

이 앱은 원래 공용 저장소 sangkukzoa-ctrl/assets에 있었고 2026-12-15에 전용 저장소로 분리되었다. 옛 저장소는 sangkukzoa-ctrl/assets-human-only로 개명되었고, 2026-12-16에 그곳의 v1.3.1·v1.3.0 릴리스와 태그도 삭제되어 이 앱의 흔적은 남아 있지 않다. 그곳에서 개발하지 마라.

너는 ABACUS.AI 일반 CHAT LLM의 DeepSeek Flash 4.1에서 작업한다. **에이전트를 사용하지 마라.** GitHub 연동에서 실제로 허용되는 읽기/쓰기/Actions 기능만 사용하고, 실행하지 않은 작업은 실행했다고 보고하지 마라.

프로젝트 철학: PDF -> PNG/JPG 변환 하나에 집중하는 무료·무광고·무회원가입·무인터넷·무제한 Android 유틸리티. PDF 다중 일괄 변환, SAF 파일 저장, 원본 JPEG 무손실 추출 별도 모드, 한국어/영어 지원. 개발자 이름 2bornot, 앱명 Just PDF to Image. 기존 package/applicationId com.hsiwan.pdfimage를 보존하라. 원본 서명 개인키와 비밀번호를 공개 저장소에 올리지 마라.

배포는 2026-12-15 결정으로 구글 플레이가 주 채널이고 GitHub 릴리스는 v1.3.1에서 동결되었다. 업로드 키는 앱당 1개이며 비공개 보관 저장소에만 있고 이 리포에는 없다. Play App Signing이 앱 서명 키를 보관·재서명하므로, GitHub APK 설치 사용자가 Play판으로 옮길 때는 1회 재설치가 필요하다.

**이번 대화에서 새 개발 지시를 하는 것이 아니다.** 지금은 인수인계 서류와 실제 프로젝트 파일을 검토하여 현재 출시/빌드/환경을 정확히 이해하고, 연결 권한 및 재개 가능 상태를 짧지만 구체적으로 보고하라. 새 기능 구현, 파일 수정, 커밋, Actions 실행, 릴리스 발행은 시작하지 마라. 이후 내가 개발 과제를 지시하거나 승인된 작업 중 "진행"이라고 하면 STATE.json/TASKS.md와 당시 로그를 기준으로 바로 작업을 이어가라. 이미 제공된 요구사항을 반복 질문하지 마라.
