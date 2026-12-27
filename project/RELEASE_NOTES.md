# Just PDF & Image v1.4.4 — by 2bornot

## 한국어

- 파일을 추가할 때 표준 안드로이드 앱 선택 창(항상 / 한 번만)이 뜨도록 고쳤습니다. `Intent.createChooser`가 만든 인텐트에 `Intent.EXTRA_AUTO_LAUNCH_SINGLE_CHOICE=false`를 넣었습니다. 처리할 앱이 하나뿐일 때 선택 창을 건너뛰는 안드로이드 기본 동작을 끄는 값입니다.
- PDF 추가와 이미지 추가 모두 같은 방식입니다.
- Android 10(API 29) 이상에서 적용됩니다. Android 8~9는 시스템이 이 값을 무시하고 이전처럼 바로 엽니다.
- versionCode 10 / versionName 1.4.4. 패키지명과 서명은 그대로입니다.

## English

- Adding files now shows the standard Android app chooser (Always / Just once). The chooser intent carries `Intent.EXTRA_AUTO_LAUNCH_SINGLE_CHOICE=false`, which turns off Android's default of skipping the chooser when only one handler exists.
- Both the PDF picker and the image picker use it.
- Applies on Android 10 (API 29) and later. Android 8-9 ignore the extra and open the single handler directly as before.
- versionCode 10 / versionName 1.4.4. Package name and signing identity unchanged.

---

# Just PDF & Image v1.4.0 — by 2bornot

## 한국어

**PDF를 이미지로, 이미지를 PDF로. 그게 전부입니다.**

무료 · 광고 없음 · 인터넷 불필요 · 변환 횟수 제한 없음.

### 새 기능 — 이미지를 PDF로

- 사진 여러 장을 원하는 순서대로 묶어 PDF 한 부로 저장
- 목록에서 ↑↓로 순서 변경, 파일명 순·촬영 시각 순 정렬
- A4 / Letter / 이미지에 맞춤, 맞춤·채움 배치, 여백 3단계
- 150/200/300 DPI. 원본을 키우지 않고 줄이기만 하므로 용량이 예측됩니다
- 카메라 EXIF 회전을 적용해 세로 사진이 눕지 않습니다
- 모든 페이지가 끝난 뒤에만 저장하므로 중간에 실패해도 깨진 PDF가 남지 않습니다
- 결과 화면에 실제 파일 용량을 표시합니다

### 그대로인 것

- PDF → PNG/JPG 변환, 원본 JPEG 무손실 추출, 페이지 범위, 진행률·취소
- 패키지명 `com.hsiwan.pdfimage` — 기존 설치 위에 업데이트됩니다
- 광고·계정·분석·인터넷 권한 없음. 새 권한도 늘지 않았습니다
- 한국어·영어 지원

**이름 변경:** 앱 이름을 **Just PDF & Image**로 바꿨습니다. 양방향 변환기가 되었기 때문이며, 패키지명과 서명은 그대로입니다.

## English

**PDF to images. Images to PDF. Nothing else.**

Free · No ads · Offline · No conversion limits.

### New — images to PDF

- Combine several photos into one PDF, in the order you set
- Reorder with ↑↓, or sort by file name / capture time
- A4, Letter or fit-to-image; fit or fill placement; three margin levels
- 150/200/300 DPI. Resolution only ever shrinks the original, so file size stays predictable
- Camera EXIF rotation is applied, so portrait photos are not sideways
- The PDF is written only after every page succeeds, so a failure never leaves a broken file
- The result line reports the actual file size

### Unchanged

- PDF → PNG/JPG conversion, lossless original JPEG extraction, page ranges, progress and cancel
- Application ID `com.hsiwan.pdfimage` — updates install over the existing app
- No ads, accounts, analytics or `INTERNET` permission. No new permission was added
- Korean and English

**Rename:** the app is now **Just PDF & Image** because it converts both ways. Package name and signing identity are unchanged.

---
MIT (app source). PDFBox-Android is Apache 2.0 licensed.
