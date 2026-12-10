# 변경 기록

버전마다 생성된 프로젝트에 바뀌는 것이다. 만든 프로젝트는 `/android-harness:update-harness` 로 가져온다 (README "하네스 업데이트 가져오기"). 새 버전은 맨 위에 쓴다.

## 0.2.0 — 2026-12-10

### 바뀌는 것
- **UI 라이브러리 모듈 종류** `harness.android.library.compose` (`AndroidLibraryComposeConventionPlugin`): 라이브러리 + Compose 만 붙인다 (Hilt·lifecycle·`:core:testing` 없음). 화면·ViewModel 없이 여러 Feature 가 쓰는 테마·공용 컴포넌트·그리기 자원 모듈(`:core:designsystem` 등)에 쓴다. ARCHITECTURE §2 모듈 종류·의존 규칙, §3 "UI 라이브러리 모듈 추가".
  - `libs.versions.toml` 에 `harness-android-library-compose` 가 생겨 build-logic 은 `libs.plugins.harness.android.library.asProvider()` 로 참조한다. 모듈의 `alias(libs.plugins.harness.android.library)` 는 그대로다.
- **모듈 경계 검사**: 이 플러그인을 적용한 모듈이 `:core:model`·`:core:data`·부수효과 라이브러리(`sideEffectGroups`)에 의존하면 Gradle 구성 단계에서 실패한다.
- **CONVENTIONS §2 "UI 쪽 그리기 자원 디코딩"**: 번들 그림·글꼴은 UI 라이브러리에서 생성자로 주입한 디스패처로 메인 밖에서 디코딩한다 (기본값은 그 클래스 한 곳, 테스트에서 바꾼다). `/arch-review` 점검 항목도 맞췄다.
- **ARCHITECTURE §1 "읽기 전용 환경 조회"** (단방향 규칙 4 의 예외): 화면(`<Name>Route`)이 TalkBack 켜짐·글꼴 크기·다크 모드·화면 크기·로캘·애니메이션 배율을 읽기만 해 표시 방식을 고를 수 있다. 쓰기·리스너 등록은 지금처럼 데이터 레이어. 목록 밖 값은 합의 후 PRODUCT §3.
- **`/pr` CI 지켜보기**: push 하거나 PR 을 만든 뒤 `gh pr checks --watch` 로 CI 가 끝날 때까지 지켜보고, 실패한 체크의 원인(로그)과 CI 리뷰 지적(처리 추천 포함)을 보고한다. 보고 절이 §7 로 옮겨졌다.
- **`/pr` 스크린샷**: 스크린샷은 지금처럼 선택이지만, 사용자가 직접 첨부하는 대신 UI 변경이 있으면 Claude 가 에뮬레이터·기기에서 `adb exec-out screencap` 으로 찍고(움직임은 `screenrecord` + ffmpeg GIF), 사용자 계정의 비밀 Gist 에 올려 커밋 SHA 고정 주소를 PR 본문에 넣는다. 찍을 수 없으면 비워 두고 이유를 보고한다 (PR 은 막지 않는다). 비밀 Gist 는 주소를 아는 누구나 볼 수 있으므로 공개 레포가 아니면 올리기 전에 사용자에게 확인받는다. PR 템플릿 스크린샷 절의 안내와 CONVENTIONS §5 의 스크린샷 행이 바뀌었다.

### 업데이트 때 할 일
- 이 플러그인을 프로젝트에서 직접 더했으면 `AndroidLibraryComposeConventionPlugin.kt` 는 양쪽에서 새로 만든 파일 충돌(add/add)로, `build-logic/convention/build.gradle.kts`·`libs.versions.toml` 은 같은 곳을 고친 내용 충돌로 나온다. 하네스 쪽으로 정리한다. docs/PRODUCT.md §2·§3 에 이 플러그인·디코딩 예외·환경 조회를 대신하려고 적어 둔 프로젝트 결정·규칙 줄은 지우거나 ARCHITECTURE·CONVENTIONS 의 해당 절을 가리키게 바꾼다.
- 스크린샷을 올리려면 `gh` 토큰에 `gist` 범위가 있어야 한다 (`gh auth status` 의 Token scopes. 없으면 `gh auth refresh -h github.com -s gist`). 찍으려면 Android SDK 의 에뮬레이터나 연결된 기기, `ffmpeg`(GIF) 가 필요하다.

## 0.1.2
- 템플릿 CI 의 `marocchino/sticky-pull-request-comment` 를 3.0.5 로 올렸다.

## 0.1.1
- Dependabot 이 템플릿 워크플로(`template/.github/workflows`)를 읽도록 경로를 고쳤다 (이 레포 설정. 생성된 프로젝트는 바뀌지 않는다).

## 0.1.0
- 첫 버전.
