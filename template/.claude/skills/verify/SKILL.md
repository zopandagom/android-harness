---
name: verify
description: __APP_NAME__ 변경 사항을 lint → 빌드 → 테스트 순서로 로컬 검증하고 실패 원인을 요약한다. 코드 수정을 마쳤을 때, 커밋하기 전에, 또는 사용자가 "검증", "테스트 돌려", "빌드 확인"을 요청할 때 사용한다.
context: fork
agent: general-purpose
model: sonnet
---

# verify

CI(`.github/workflows/ci.yml`)와 같은 Makefile 타깃으로 검증한다. 로컬에서 통과하면 CI 에서도 통과해야 한다.

서브에이전트로 실행된다. 빌드 로그는 여기서 소화하고, 호출한 쪽에는 **아래 보고 형식만** 돌려준다. 로그 원문을 붙여 넣지 않는다.

## 순서

1. **Lint** — `make lint` (ktlint 와 Android Lint 를 차례로 돈다. 하나만 다시 돌리려면 `make ktlint`·`make android-lint`)
   - ktlint 위반이면 `make format` 을 한 번 실행한 뒤 다시 `make lint` 를 실행한다.
   - 그래도 남는 오류는 대부분 아키텍처 규칙이다: Android Lint 커스텀 규칙(`:lint`, 결과는 각 모듈의 `build/reports/lint-results-*.txt`·`.html`)이나 모듈 경계 검사(Gradle 구성 단계의 `모듈 경계 위반` 메시지). 억제(`@Suppress`·`tools:ignore`·baseline)로 숨기지 않고(CONVENTIONS §6) docs/harness/ARCHITECTURE.md 에 맞게 코드나 의존을 고친다.
2. **Build & Test** — `make test` (timeout 은 10분으로 넉넉하게)
   - 모든 모듈을 빌드(`assembleDebug`)하고 로컬 단위 테스트(`test`, debug 변형)를 돌린다. 기기 UI 테스트(`make android-test`)는 포함하지 않는다.
   - `make test` 는 Gradle 전에 git 훅 테스트(`test-hooks`)를 먼저 돌린다.
3. **실패 분석**
   - 훅 테스트 실패는 출력의 `FAIL <사례>` 줄과 그 아래 들여쓴 출력을 보고한다 (Gradle 까지 가지 않는다).
   - 빌드 오류는 Gradle 출력의 `e: ` 줄(Kotlin 컴파일 오류)과 `What went wrong` 아래 줄을 본다.
   - 테스트 실패는 결과 XML 에서 실패한 테스트와 메시지를 읽는다. 사람이 볼 보고서는 `<모듈>/build/reports/tests/` 에 있다.
     ```bash
     grep -l '<failure' $(find . -path '*/build/test-results/*' -name '*.xml')
     grep -h -A3 '<failure' $(find . -path '*/build/test-results/*' -name '*.xml') | head -40
     ```
   - Android SDK 를 못 찾으면(`SDK location not found`) `ANDROID_HOME` 이 맞는지 확인한다 (없으면 Makefile 이 `~/Library/Android/sdk` 를 쓴다).

## 보고 형식

- 통과: `lint ✓ · build ✓ · test ✓ (N개)` 한 줄.
- 실패: 단계, 파일:줄, 원인 한 줄, 수정 방향. 고쳤다면 무엇을 고쳤는지와 재실행 결과.
- 실패를 숨기거나 테스트를 건너뛰어 통과시키지 않는다. 테스트를 삭제하거나 `@Ignore` 로 바꿔야 할 것 같으면 먼저 사용자에게 묻는다 (CONVENTIONS §3).
