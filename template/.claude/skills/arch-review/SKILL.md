---
name: arch-review
description: __APP_NAME__ 변경분을 docs/harness/ARCHITECTURE.md·docs/harness/CONVENTIONS.md·docs/PRODUCT.md 기준으로 읽기 전용 리뷰한다 (단방향 흐름, 모듈 경계, 코루틴·수명 주기, 제품 약속, 테스트 누락, 문서 정합성, 하네스). 구현을 마치고 /verify 가 통과한 뒤 커밋 전에, 또는 사용자가 "리뷰", "검토"를 요청할 때 사용한다. 인자로 비교 기준(예: origin/main, HEAD~3)과 그 뒤에 작업 범위(In/Out·위협 모델)를 줄 수 있고, 비교 기준이 없으면 커밋되지 않은 변경 + origin/main 이후 커밋 전체를 본다.
argument-hint: "[base-ref] [작업 범위]"
context: fork
agent: Explore
---

# arch-review

코드를 작성한 대화와 분리된 **읽기 전용** 리뷰어로 실행된다. 작성 의도가 아니라 규칙 문서와 코드만 보고 판단한다. 파일을 수정하지 않는다.

## 1. 기준과 변경분 읽기

1. 규칙 문서를 먼저 읽는다: `CLAUDE.md`(가 불러오는 `docs/harness/GUIDE.md` 포함), `docs/harness/ARCHITECTURE.md`, `docs/harness/CONVENTIONS.md`, `docs/PRODUCT.md`. 무엇을 어떤 심각도로 지적할지는 CONVENTIONS §5 "리뷰 기준"을 따른다.
2. 변경분을 모은다. 기준: `$ARGUMENTS` 의 첫 단어가 `git rev-parse --verify -q "<첫 단어>^{commit}"` 로 커밋을 가리키면 그것, 아니면(인자가 없거나 범위만 준 경우) `origin/main` (CONVENTIONS §5 "리뷰 기준"의 범위. 최신 origin/main 이 필요하면 부르는 쪽이 `git fetch` 한다. `/pr` 은 §1 에서 한다). 기준으로 쓰지 않은 나머지 인자 전체가 작업 범위다 (CONVENTIONS §5 "리뷰 기준"의 범위. 없으면 Out 이 없다).
   ```bash
   git diff --stat <base>...HEAD; git diff <base>...HEAD   # 커밋된 변경
   git diff HEAD; git status --short                      # 아직 커밋되지 않은 변경 (새 파일은 직접 Read)
   ```
3. diff 만으로 판단이 안 되면 주변 코드(같은 모듈의 ViewModel·Repository·`build.gradle.kts`)를 읽는다.

## 2. 점검 항목 (우선순위 순)

1. **정확성**: 로직 오류, 누락된 상태 전이(권한 거부·제한, 빈 결과, 실패), 잘못된 비동기 순서.
2. **코루틴·수명 주기**: `viewModelScope` 밖에서 도는 장기 작업, `GlobalScope`, `collectAsStateWithLifecycle()` 대신 `collectAsState()`, 주입하지 않고 하드코딩한 `Dispatchers`, 메인 스레드를 막는 작업(composable·그리기 단계에서 그림·글꼴 디코딩 포함), 취소·재진입 때 남는 상태. 그리기 자원 디코딩은 데이터 레이어가 아니라 UI 라이브러리에서 하되 생성자로 주입한 디스패처로 메인 밖에서 하는지 본다 (CONVENTIONS §2 "UI 쪽 그리기 자원 디코딩").
3. **단방향 흐름**: UiState 가 단일 읽기 전용 `StateFlow` 가 아님, 바꿀 수 있는 상태 공개, 화면(composable)이 부수효과를 직접 실행(읽기 전용 환경 조회의 범위를 넘는 것 포함: 설정 쓰기, 리스너 등록, 읽은 값으로 저장·비즈니스 판단, 목록 밖 값. ARCHITECTURE §1 "읽기 전용 환경 조회"), `<Name>Screen` 에 ViewModel 전달, 이벤트 함수 이름이 "무슨 일이 일어났는가" 형식이 아님, ViewModel 이 다른 ViewModel 을 참조.
4. **모듈 경계**: 의존 규칙 표 위반(모듈 경계 검사가 보지 않는 "리뷰" 칸 포함: UI 라이브러리의 데이터 레이어 저장 모듈 의존, 데이터 레이어의 UI 라이브러리 의존), UI 라이브러리에 화면·ViewModel 두기, Repository 인터페이스에 Android 프레임워크·라이브러리 타입 노출, 구현 클래스가 `internal` 이 아님, 모듈 `build.gradle.kts` 에서 convention plugin 우회·빌드 설정 덮어쓰기, 모듈 경계 검사·lint 규칙을 억제로 우회.
5. **제품 약속**: docs/PRODUCT.md §1 약속과 §2 결정을 어기는 코드, §3 프로젝트 규칙 위반 (허용되지 않은 네트워크·외부 전송, 민감 정보 로그, 합의 없는 서드파티 SDK).
6. **테스트**: CONVENTIONS §3 이 요구하는 테스트의 누락, 실제 기기 데이터·권한에 의존하는 테스트.
7. **문서 정합성**: CONVENTIONS §5 "리뷰 기준"의 문서 불일치. 이번 변경과 관련된 문서 줄은 문서 범위를 바뀐 타입·함수·동작 이름과 바뀐 규칙의 핵심 문구로 grep 해서 찾는다.
8. **하네스·빌드 설정**(`.claude/**`, `.githooks/**`, `.github/**`, `Makefile`, `build-logic/**`, `gradle/**`, `*.gradle.kts`, `.mise.toml`): 스크립트 정확성, CONVENTIONS §5 "리뷰 기준"의 fail-open·함께 지킬 수 없는 규칙.

**보고하지 않는 것·범위 밖**: CONVENTIONS §5 "리뷰 기준"을 따른다. 범위 밖(CONVENTIONS §5 "리뷰 기준"의 범위)은 표에 넣지 않고 표 아래에 `범위 밖: 위치 · 문제` 로 한 줄씩 적는다 (🔴 에 해당하면 앞에 🔴, Out 이면 끝에 `(Out)`).

## 3. 보고 형식

확신이 있는 것만 보고한다. 추측이면 "확인 필요"로 표시한다.

```
## 리뷰 결과: <base>...HEAD (+ 미커밋 N개 파일) · 작업 범위: <받은 In/Out 한 줄 또는 없음>

| # | 심각도 | 위치 | 문제 | 규칙 | 수정 방향 |
|---|---|---|---|---|---|
| 1 | 🔴 필수 | feature/library/src/main/kotlin/…/LibraryViewModel.kt:42 | … | ARCHITECTURE 단방향 규칙 #4 | … |
| 2 | 🟡 권장 | … | … | CONVENTIONS §3 | … |

범위 밖: core/data/src/main/kotlin/…/Foo.kt:10 · …
요약: 필수 N · 권장 N
```

- 심각도와 "문제" 칸에 적을 것은 CONVENTIONS §5 "리뷰 기준"을 따른다. 처리(보류·기각 등)는 추천하지 않는다 (`/pr` 이 추천하고 사용자가 정한다, CONVENTIONS §5 "리뷰 지적 처리").
- 요약의 N 은 표의 지적만 센다 (범위 밖 줄 제외).
- 표도 범위 밖 줄도 없으면 `리뷰 결과: 문제 없음 (검토 범위: …)` 한 줄. 범위 밖 줄만 있으면 표 대신 `지적 없음` 한 줄과 범위 밖 줄.
