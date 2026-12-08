# __DISPLAY_NAME__

<!-- new-android-app: 앱 설명 한두 문장과 핵심 약속을 적고 이 주석을 지운다 -->

## 핵심 기능 (MVP)
<!-- new-android-app: DEVELOPMENT_PLAN 의 MVP 기능을 목록으로 요약하고 이 주석을 지운다 -->

## 기술 스택
- Kotlin, Jetpack Compose (구글 앱 아키텍처: UI 레이어 ViewModel + 단방향 UiState, 데이터 레이어 Repository), Hilt, 코루틴·Flow
- Android minSdk __MIN_SDK__, compileSdk 37.2
- Gradle 모듈 구조 (`:app` / `:feature:*` / `:core:model`·`:core:data`·`:core:testing` / `:lint`), build-logic convention plugin
<!-- new-android-app: 앱이 쓸 Jetpack·Android 라이브러리(저장소, 백그라운드 작업 등)를 줄로 추가하고 이 주석을 지운다 -->

## 시작하기
```bash
make bootstrap     # mise 로 JDK·ktlint 설치, git 훅(pre-commit: main 커밋 차단·ktlint, pre-merge-commit: main 머지 커밋 차단, pre-push: main push 차단) 연결
make build         # 디버그 APK 빌드 (Android SDK 는 ANDROID_HOME, 없으면 ~/Library/Android/sdk)
make test          # 전체 모듈 빌드 + 로컬 단위 테스트 + git 훅 테스트
make test-hooks    # git 훅 동작 테스트만 (임시 레포에서 main 커밋·머지 커밋·push 차단과 기능 브랜치 통과 확인)
make lint          # ktlint + Android Lint(아키텍처 규칙 포함). 따로 돌리려면 make ktlint · make android-lint (make format 으로 ktlint 자동 수정)
make android-test  # 기기·에뮬레이터에서 UI 테스트 (연결된 기기 필요)
```
Android Studio 에서는 프로젝트 루트를 연다.

## 문서
- [제품 결정: 약속·기술 결정·프로젝트 규칙](docs/PRODUCT.md)
- [아키텍처](docs/harness/ARCHITECTURE.md)
- [개발 규칙: 해야 할 것 / 하지 말아야 할 것](docs/harness/CONVENTIONS.md)
- [개발 계획과 로드맵](docs/DEVELOPMENT_PLAN.md)
- [작업 진행 방식과 완료 기준](docs/harness/WORKFLOW.md)
- [Claude Code 작업 안내](CLAUDE.md)

이 프로젝트는 [android-harness](https://github.com/zopandagom/android-harness) 템플릿으로 만들었다 (`.harness-version`). 하네스 변경은 플러그인을 업데이트한 뒤 `/android-harness:update-harness` 로 가져온다.
