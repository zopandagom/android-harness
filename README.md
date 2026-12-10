# android-harness

새 Android 앱 프로젝트를 **앱 이름과 설명만 넣으면 바로 개발을 시작할 수 있는 상태**로 만들어 주는 Claude Code 플러그인이다. iOS·macOS 는 [ios-harness](https://github.com/zopandagom/ios-harness) 를 쓴다.

## 만들어지는 것
| 영역 | 내용 |
|---|---|
| 프로젝트 구조 | Gradle 멀티 모듈: `:app`(조립 지점) · `:feature:home`(Compose 화면 + ViewModel + Tests) · `:core:model`(순수 Kotlin 도메인 값) · `:core:data`(Repository + Hilt 바인딩) · `:core:testing`(테스트 더블) · `:lint`(커스텀 규칙). 빌드 설정은 `build-logic` 의 convention plugin(application·feature·library·library.compose·jvm.library·hilt), 버전은 `gradle/libs.versions.toml`. 공용 Compose UI 모듈(`:core:designsystem` 등)은 필요할 때 `harness.android.library.compose` 로 더한다 |
| 아키텍처 규칙 | [구글 앱 아키텍처 가이드](https://developer.android.com/topic/architecture)의 UI 레이어(ViewModel + 읽기 전용 `StateFlow` UI 상태, 이벤트 함수)와 데이터 레이어(Repository), Hilt. **모듈 경계는 Gradle 구성 단계에서 검사**(Feature 끼리·core→Feature 의존, 테스트 더블의 본 코드 의존, 부수효과 라이브러리 위치, UI 라이브러리의 도메인·데이터 레이어 의존)하고, **Android Lint 커스텀 규칙**이 ViewModel 의 바꿀 수 있는 상태 공개를 막는다 |
| 도구 | mise 로 버전 고정한 JDK 21 · ktlint, Gradle wrapper(체크섬 고정), `Makefile` (`bootstrap` `build` `test` `lint` `format` `android-test` `test-hooks`) |
| Claude Code 하네스 | 스킬 `/verify` `/arch-review` `/micro-commit` `/pr`, 훅(Kotlin 자동 포맷, 고친 파일을 언급하는 문서 알림, 하네스 문서 편집 차단), 권한 설정. 작업 범위(In/Out·수용 확인)와 리뷰 기준·지적 처리 규칙(로컬·CI 리뷰 공통, `/pr` 이 CI 지적을 모아 답한다). `/pr` 은 UI 변경이면 에뮬레이터·기기 스크린샷(선택, 움직임은 GIF)을 Claude 가 직접 찍어 비밀 Gist 에 올려 본문에 넣고, push 뒤 CI 가 끝날 때까지 지켜보며 실패 원인과 CI 리뷰 지적을 보고한다 |
| git 훅 | pre-commit(main 커밋 차단·ktlint), pre-merge-commit(main 머지 커밋 차단), pre-push(main push 차단). `make test-hooks` 가 임시 레포에서 동작을 확인하고 `make test`·CI 에 포함 |
| GitHub | CI(ubuntu: ktlint·Android Lint + 줄 단위 어노테이션, 빌드·단위 테스트 + PR 코멘트 요약, `ci-result` 집계 체크), Claude Review 워크플로, PR 템플릿, Dependabot(Actions·Gradle). 생성 시 머지 방식·유형 라벨·main 룰셋까지 설정 |
| 문서 | 프로젝트 소유: `CLAUDE.md` · `docs/PRODUCT.md`(제품 약속·기술 결정·프로젝트 규칙) · `docs/DEVELOPMENT_PLAN.md` — 앱 설명으로 채운다. 하네스 소유: `docs/harness/`(`ARCHITECTURE` · `CONVENTIONS` · `WORKFLOW` · CLAUDE.md 가 불러오는 `GUIDE`) — 고치지 않고 업데이트로만 바뀐다 |

## 사용법
```text
# 처음 한 번: 마켓플레이스와 플러그인 설치 (Claude Code 안에서)
/plugin marketplace add zopandagom/android-harness
/plugin install android-harness@android-harness

# 새 프로젝트를 만들 때
/android-harness:new-android-app 영수증 사진에서 지출을 정리하는 앱. 데이터는 기기 밖으로 나가지 않는다.
```
스킬이 앱 이름·패키지·minSdk·레포 이름 같은 기본값을 제안하고, 확인을 받은 뒤 생성 → 문서 채우기 → `make lint && make test` → GitHub 레포 생성·설정까지 진행한다. 레포 생성 전에는 다시 확인을 받는다.

필요한 것: Android SDK([Android Studio](https://developer.android.com/studio) 설치, 기본 위치가 아니면 `ANDROID_HOME`), [mise](https://mise.jdx.dev), [gh](https://cli.github.com)(로그인 상태), jq. JDK 는 mise 가 설치한다.

### 생성 후 직접 할 일
1. **Claude GitHub App** 을 새 레포에 설치 (모든 레포에 설치했다면 생략)
2. **`CLAUDE_CODE_OAUTH_TOKEN` 시크릿**: `claude setup-token` → `gh secret set CLAUDE_CODE_OAUTH_TOKEN --repo <owner/repo>`
3. Play 배포 전에 Play Console 가입, 업로드 키 생성(커밋하지 않는다), 임시 아이콘 교체
4. (선택) 팀 구현(CONVENTIONS §6)을 Agent Teams 로 하려면 Claude Code 사용자 설정에 `CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS=1`. 없으면 서브에이전트로 대신한다

### 하네스 업데이트 가져오기
만든 프로젝트는 템플릿의 사본이라 플러그인을 업데이트해도 저절로 바뀌지 않는다. 플러그인을 업데이트한 뒤 프로젝트에서 가져온다.
```text
claude plugin marketplace update android-harness && claude plugin update android-harness@android-harness   # 터미널, 끝나면 Claude Code 재시작
/android-harness:update-harness                                                                            # 프로젝트 디렉터리의 Claude Code 안에서
```
버전마다 바뀐 것은 [CHANGELOG.md](CHANGELOG.md) 에 있다. `.harness-version` 에 적힌 버전·입력으로 만들 때의 템플릿과 지금 템플릿을 각각 만들어 **그 차이만** 프로젝트에 3-way 로 합친다. 프로젝트에서 채운 제품 내용과 직접 고친 규칙은 그대로 남고, 하네스 변경과 같은 곳을 고친 파일만 충돌로 나와 Claude 가 정리안을 내고 확인받는다. 하네스 소유 문서(`docs/harness/`)는 합치지 않고 새 버전으로 바뀐다.

이 앱만의 규칙은 `docs/PRODUCT.md` §3 에 더한다. `docs/harness/` 편집은 Claude Code 훅이 막고 `make lint`·CI 가 `CHECKSUMS` 로 잡는다. 하네스 규칙을 바꿔야 하면 이 레포에 반영하고 업데이트로 받는다.

### 스크립트만 쓰기
```bash
scripts/new-app.sh --dest ../my-app-android --name MyApp --package io.github.me.myapp [--display-name 내앱] [--min-sdk 26] [--allow-network]
scripts/publish.sh ../my-app-android me/my-app-android private    # 첫 커밋 · 레포 생성 · 설정 · git 훅
scripts/setup-github.sh me/my-app-android                         # 레포 설정만 다시
scripts/update-app.sh ../my-app-android [--from <ref>]            # 하네스 변경을 3-way 로 합치기 (커밋하지 않음)
```
`new-app.sh` 로 만든 문서에는 `<!-- new-android-app: … -->` 자리 표시가 남는다. 스킬을 쓰면 Claude 가 채운다.

## 구조
```
.claude-plugin/            plugin.json · marketplace.json (이 레포가 곧 마켓플레이스이자 플러그인)
CHANGELOG.md               버전마다 생성된 프로젝트에 바뀌는 것 (update-harness 가 가져온 구간을 보여 준다)
skills/new-android-app/    생성 스킬
skills/update-harness/     만든 프로젝트에 하네스 변경을 가져오는 스킬
scripts/                   new-app.sh · publish.sh · setup-github.sh · update-app.sh · test-template.sh
template/                  생성될 프로젝트 원본 (토큰: __APP_NAME__ __DISPLAY_NAME__ __PACKAGE__ __MIN_SDK__,
                           경로 토큰: __PACKAGE_PATH__, 선택 블록: >>> no-network)
.github/workflows/         template.yml — 템플릿으로 샘플 앱을 만들어 lint · 빌드 · 테스트 · 모듈 경계 검사
                           claude-review.yml — PR 을 Claude 가 리뷰 (/pr 로컬 리뷰와 같은 기준)
                           tag-version.yml — 버전이 바뀌면 android-harness--v<version> 태그 (update-app.sh 의 비교 기준)
```

## 라이선스
MIT
