# android-harness

새 Android 앱 프로젝트를 만드는 Claude Code 플러그인이다. iOS 는 별도 레포(ios-harness)다. 사용자 문서는 [README.md](README.md).

## 구조
- `template/` — 생성될 프로젝트 원본. 그 안의 `CLAUDE.md`·`.claude/`·`docs/` 는 **생성될 프로젝트용**이다. 이 레포 작업 규칙으로 읽지 않는다.
- `scripts/new-app.sh` — 복사 + 토큰 치환(경로의 `__PACKAGE_PATH__` 펼치기 포함) + 블록 처리(`>>> no-network`) + `.harness-version` 기록.
- `skills/new-android-app/SKILL.md` — 입력 받기 → 생성 → 문서 채우기 → 검증 → 레포 생성.
- `CHANGELOG.md` — 버전마다 생성된 프로젝트에 바뀌는 것. `update-harness` 가 가져온 구간을 보고에 보인다.
- `scripts/update-app.sh` · `skills/update-harness/SKILL.md` — 만든 프로젝트에 하네스 변경을 가져온다. `.harness-version` 의 버전·입력으로 옛·새 템플릿을 각각 만들어 그 차이를 3-way 로 합친다.
- `.claude/skills/` — **이 레포 작업용** 스킬 (`/micro-commit`, `/pr`). 플러그인으로 배포되지 않는다.

## 작업 흐름
1. `feat|fix|chore/<요약>` 브랜치에서 작업한다. main 에 직접 커밋·push 하지 않는다.
2. 템플릿·스크립트를 바꿨으면 `scripts/test-template.sh` 로 확인한다.
3. `/micro-commit` — **사용자가 지시할 때만.** 목적별 커밋만 한다 (서브에이전트).
4. `/pr [draft]` — **사용자가 지시할 때만.** 마지막 커밋 검증(`verify-head.sh`: 템플릿 테스트·버전·CHANGELOG 확인·JSON/YAML/셸 문법) + 레포 규칙 리뷰 → PR. 실패·지적이 있으면 멈춘다. push 뒤에는 CI 가 끝날 때까지 지켜보고 결과를 보고한다. PR 에는 CI Claude 리뷰(`.github/workflows/claude-review.yml`)가 같은 기준(`.claude/skills/pr/review-criteria.md`)으로 돌고, 열린 PR 에서 `/pr` 을 다시 실행하면 그 지적도 모은다.
- 커밋 서명 줄은 `Co-Authored-By: Claude Code <noreply@anthropic.com>` 이다.

## 규칙
- 템플릿을 바꾸면 `scripts/test-template.sh` 로 확인한다 (샘플 앱 생성 → `make lint` → `make test` → 모듈 경계 위반 검출, 네트워크 허용 변형의 ktlint·lint 규칙). CI 의 `Template` 워크플로도 같은 스크립트를 쓴다. 로컬에는 Android SDK(`ANDROID_HOME`, 없으면 `~/Library/Android/sdk`)가 필요하다.
- 템플릿 Kotlin 은 `template/` 에서 `mise exec -- ktlint '**/*.kt' '**/*.kts'` 로 포맷을 맞춘다. 토큰 때문에 나는 `package-name`·`class-naming` 위반만 남아야 한다. 프로젝트 패키지 import 는 `.editorconfig` 의 `ij_kotlin_imports_layout` 으로 맨 앞 그룹에 두어, 치환 뒤에도 정렬이 맞는다.
- 토큰은 `__APP_NAME__` `__DISPLAY_NAME__` `__PACKAGE__` `__MIN_SDK__` 와 경로 전용 `__PACKAGE_PATH__` 뿐이다. 새 토큰을 만들면 `new-app.sh` 의 치환·잔여 검사와 README 를 함께 고친다.
- 선택 블록은 `>>> no-network` 하나다. 블록을 지운 자리가 포맷(ktlint)과 컴파일을 깨지 않게 쓴다 (예: `listOf(…)` 대신 `buildList { add(…) }`, 빈 줄은 블록 안에). 블록을 지워 `package` 줄만 남는 Kotlin 파일은 `new-app.sh` 가 지운다. 블록을 바꾸면 `test-template.sh` 의 두 변형이 모두 통과해야 한다.
- 제품마다 다른 내용은 템플릿에 넣지 않고 `<!-- new-android-app: … -->` 자리 표시로 남겨 스킬이 앱 설명으로 채우게 한다. 자리 표시를 추가·삭제하면 SKILL.md §3 표도 맞춘다.
- `template/docs/harness/` 는 생성된 프로젝트에서 하네스 소유(고치지 않고 업데이트 때 통째로 바뀜)다. 제품마다 다른 내용과 자리 표시는 넣지 않고 프로젝트 소유 문서(`template/docs/PRODUCT.md`·`DEVELOPMENT_PLAN.md`·`CLAUDE.md`)에 둔다 (`new-app.sh` 가 자리 표시가 있으면 실패한다). 하네스 소유 경로를 바꾸면 `update-app.sh` 의 `owned`, `new-app.sh` 의 자리 표시 거부·`CHECKSUMS` 생성, 템플릿 훅·Makefile·CI 의 `docs/harness`, `test-template.sh` 의 업데이트·보호 검사를 함께 고친다.
- 사용자에게 보이는 변경(스킬·스크립트·템플릿)을 배포할 때는 `.claude-plugin/plugin.json` 의 `version` 을 올리고, `CHANGELOG.md` 맨 위에 그 버전 항목(생성된 프로젝트에 바뀌는 것, 업데이트 때 할 일)을 쓴다. 설치된 플러그인은 버전이 바뀌어야 갱신된다. main 에 들어오면 `tag-version.yml` 이 `android-harness--v<version>` 태그를 단다 (`update-app.sh` 가 옛 템플릿을 찾는 기준이라 지우거나 옮기지 않는다).
- `new-app.sh` 의 인자를 바꾸면 `update-app.sh` 가 옛 `new-app.sh` 에도 같은 인자를 넘기므로, 옛 이름은 계속 받는다. `.harness-version` 의 키를 바꾸면 `update-app.sh` 의 읽기도 맞춘다.
- 생성된 프로젝트에서 개선한 하네스(스킬·훅·CI)를 가져올 때는 제품 고유 내용(앱 이름, 제품 약속, 고유 lint 규칙)을 걷어 내고 넣는다.
- 버전은 `template/gradle/libs.versions.toml`(라이브러리·플러그인)과 `template/.mise.toml`(JDK·ktlint)에만 둔다. Kotlin 은 Hilt(kotlin-metadata-jvm)가 읽을 수 있는 버전까지만 올린다.
- iOS 하네스(ios-harness)와 공통인 하네스(git 훅, `/pr`·`/micro-commit`, 리뷰 기준, CI 집계, `update-app.sh`)를 고치면 그쪽에도 옮길지 확인한다.
- 공개 레포다. 서명 키·개인 패키지 이름·비밀값을 넣지 않는다.
