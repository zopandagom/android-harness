# 아키텍처

두 가지 결정 위에 서 있다.

1. **구글 앱 아키텍처의 단방향 흐름.** [앱 아키텍처 가이드](https://developer.android.com/topic/architecture)대로 UI 레이어(Compose 화면 + ViewModel)와 데이터 레이어(Repository)로 나눈다. 상태는 ViewModel 에서 화면으로만 흐르고, 사용자 동작은 이벤트 함수로만 올라간다. 흐름은 규칙과 lint 로 강제한다.
2. **모듈 구조.** [모듈화 가이드](https://developer.android.com/topic/modularization)와 Now in Android 처럼 `:app` · `:feature:*` · `:core:*` 로 나눈다. 모듈 경계는 Gradle 의존 관계로 막는다. 의존하지 않은 모듈의 코드는 import 할 수 없다.

## 1. 실행 흐름

```mermaid
flowchart TD
    Screen["Screen (Compose)<br/>uiState 를 읽어 그리기만"]
    ViewModel["ViewModel (@HiltViewModel)<br/>uiState: StateFlow · 이벤트 함수"]
    Repository["Repository interface<br/>:core:data (공개)"]
    Impl["구현 (internal)<br/>Room·DataStore 등"]
    Fake["테스트 더블<br/>:core:testing · 테스트"]

    Screen -- "① 이벤트: viewModel.startButtonTapped()" --> ViewModel
    ViewModel -- "② suspend 호출 · Flow 구독" --> Repository
    Repository -. Hilt 가 주입 .-> Impl
    Repository -. 테스트가 주입 .-> Fake
    Repository -- ":core:model 값 (Flow)" --> ViewModel
    ViewModel -- "③ uiState 갱신 → ④ collectAsStateWithLifecycle 이 다시 그림" --> Screen
```

### 단방향 규칙
| # | 규칙 | 강제 |
|---|---|---|
| 1 | 화면 상태는 ViewModel 이 `StateFlow<<Name>UiState>` 하나로 공개한다(읽기 전용). 바꿀 수 있는 상태(`MutableStateFlow`·`MutableState` 등)는 `private` 이다 | lint `ExposedMutableViewModelState` |
| 2 | 화면은 ViewModel 의 **이벤트 함수**만 호출한다. 이름은 "무슨 일이 일어났는가"로 짓는다: `screenShown()`, `startButtonTapped()`, `queryChanged(query)` | 리뷰 |
| 3 | 화면은 `<Name>Route`(ViewModel 을 받아 `collectAsStateWithLifecycle()` 로 구독하고 이벤트를 연결)와 `<Name>Screen`(UiState 와 콜백만 받음)으로 나눈다. `<Name>Screen` 에 ViewModel 을 넘기지 않는다 | 리뷰 |
| 4 | 부수효과(저장, 시스템 서비스, 백그라운드 작업)는 데이터 레이어의 Repository 구현에서만 실행한다. ViewModel 은 `viewModelScope` 에서 Repository 를 부르고, composable 에서 직접 실행하지 않는다. 예외: 표시 방식을 고르려고 환경 값을 읽기만 하는 것 (아래 "읽기 전용 환경 조회") | 모듈 경계 검사(부수효과 라이브러리), 리뷰 |
| 5 | ViewModel 작업은 `viewModelScope` 에서, 화면 구독은 `collectAsStateWithLifecycle()` 로 한다. `GlobalScope` 와 메인 스레드를 막는 작업은 쓰지 않는다 | 리뷰 |
| 6 | ViewModel 끼리 직접 참조하지 않는다. 화면 간 흐름은 `:app` 이 조립하거나 공유 Repository 를 거친다 | 모듈 경계 검사 (Feature 끼리 의존 금지) |
| 7 | ViewModel 은 Hilt 가 만든다(`@HiltViewModel` + `hiltViewModel()`). 화면 안에서 생성자로 만들지 않는다 | 리뷰 |
| 8 | 화면 전용 일시 상태(애니메이션, 포커스, 시트 표시 여부)는 composable 의 `remember`·`rememberSaveable` 로 둬도 된다. 저장·외부로 남지 않으므로 규칙 4 의 부수효과가 아니다. 비즈니스 의미가 있으면 ViewModel 로 옮긴다 | 리뷰 |

### 읽기 전용 환경 조회 (규칙 4 의 예외)
화면은 기기 환경 값을 직접 읽어 **표시 방식**(문구·레이아웃·움직임·대비)을 고를 수 있다. 예: TalkBack 이 켜져 있으면 "끌어 옮기세요" 대신 "눌러 옮기세요"를 보인다. 읽기만 하므로 규칙 4 의 부수효과가 아니다. 강제는 리뷰다.

| 허용 (대표 목록) | 읽는 방법 |
|---|---|
| 접근성 서비스 켜짐 (TalkBack 등 터치 탐색, 스위치 제어) | `AccessibilityManager.isEnabled`·`isTouchExplorationEnabled` |
| 글꼴 크기 | `LocalDensity.current.fontScale` |
| 다크 모드 | `isSystemInDarkTheme()` |
| 화면 크기·방향 | `LocalConfiguration`, window size class |
| 레이아웃 방향·로캘 | `LocalLayoutDirection`, `LocalConfiguration.current.locales` |
| 움직임 줄이기 (애니메이션 배율) | `Settings.Global.ANIMATOR_DURATION_SCALE` 읽기 |

- 범위는 아래를 모두 만족하는 것이다: 읽기만 한다(설정 쓰기, 리스너·콜백·브로드캐스트 등록 같은 구독 등록을 하지 않는다), 권한이 필요 없다, 읽은 값은 표시 방식을 고르는 데만 쓰고 저장·비즈니스 판단(ViewModel 의 상태 전이, Repository 호출 여부)에 쓰지 않는다.
- `<Name>Route` 가 읽어 `<Name>Screen` 에 인자(`talkBackEnabled: Boolean` 등)로 넘긴다. `<Name>Screen` 은 상태와 인자만 받으므로 `@Preview`·UI 테스트에서 두 경우를 모두 그려 본다. 공용 UI(UI 라이브러리)는 읽지 않고 인자로 받는다.
- 값이 바뀌는 것을 따라가야 하면 Compose 가 이미 다시 그려 주는 값(`LocalConfiguration`·`LocalDensity`·`isSystemInDarkTheme()`)을 쓴다. 따라가려면 리스너를 등록해야 하는 값(예: TalkBack 켜고 끄기를 앱이 떠 있는 동안 따라가기)은 지금처럼 데이터 레이어 Repository 가 `Flow` 로 내놓는다.
- 목록에 없는 값은 위 범위에 맞아도 먼저 제안하고 합의한 뒤 쓴다. 합의하면 docs/PRODUCT.md §3 에 적는다 (CONVENTIONS §6 구조 결정).

### 예시 (온보딩을 마치는 OnboardingFeature)
```kotlin
// :core:data — 공개 계약
interface UserPreferencesRepository {
    val onboardingCompleted: Flow<Boolean>

    suspend fun completeOnboarding()
}

// :feature:onboarding
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
) : ViewModel() {
    private val saving = MutableStateFlow(false)

    val uiState: StateFlow<OnboardingUiState> =
        saving
            .map { OnboardingUiState(isSaving = it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnboardingUiState())

    fun startButtonTapped() {
        viewModelScope.launch {
            saving.value = true
            preferences.completeOnboarding()
            saving.value = false
        }
    }
}

@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OnboardingScreen(uiState = uiState, onStartClick = viewModel::startButtonTapped)
}

// :app — 화면 간 흐름은 :app 이 정한다 (규칙 6). 앱 수준 ViewModel 이 onboardingCompleted 로 상태를 만든다
when (mainUiState) {
    MainUiState.Onboarding -> OnboardingRoute()
    MainUiState.Home -> HomeRoute()
}
```

## 2. 모듈 구조

```mermaid
flowchart TD
    App[":app<br/>조립 지점"]
    subgraph Features
      Home[":feature:home"]
      Other[":feature:…"]
    end
    subgraph Core
      Data[":core:data<br/>Repository"]
      Model[":core:model<br/>도메인 값 타입·규칙"]
      Testing[":core:testing<br/>테스트 더블"]
      UI[":core:designsystem<br/>UI 라이브러리 (필요할 때)"]
    end

    App --> Home & Other
    App --> Data
    App -.-> UI
    Home & Other --> Data
    Home & Other -.-> UI
    Data --> Model
    Testing --> Data
```
`:core:testing` 은 테스트 설정(`testImplementation` 등)에서만 연결한다. 점선의 UI 라이브러리는 템플릿에 없고 필요할 때 더한다 (§3 "UI 라이브러리 모듈 추가"). `:lint` 는 convention plugin 이 모든 모듈에 `lintChecks` 로 연결한다.

### 모듈 종류
| 종류 | 위치 (Gradle 경로) | convention plugin | 역할 |
|---|---|---|---|
| App | `app` (`:app`) | `harness.android.application` + `harness.hilt` | 유일한 조립 지점. `@HiltAndroidApp` Application, `@AndroidEntryPoint` Activity, 화면 간 이동 |
| Feature | `feature/<name>` (`:feature:<name>`) | `harness.android.feature` (Compose·Hilt 포함) | 화면 하나 또는 흐름 하나. UI 레이어: `<Name>ViewModel` + `<Name>Route`/`<Name>Screen` + `<Name>UiState` |
| 데이터 | `core/data` (`:core:data`). 필요해지면 `:core:database`·`:core:datastore` 등 | `harness.android.library` + `harness.hilt` | 데이터 레이어. Repository 공개 인터페이스 + internal 구현 + Hilt 모듈 |
| 모델 | `core/model` (`:core:model`) | `harness.jvm.library` | 순수 Kotlin 도메인 값 타입·규칙 |
| 테스트 | `core/testing` (`:core:testing`) | `harness.android.library` | 테스트 더블(`Test<Name>Repository`)과 `MainDispatcherRule` |
| UI 라이브러리 | `core/designsystem` (`:core:designsystem`) 등. 템플릿에 없고 필요할 때 더한다 | `harness.android.library.compose` (Compose 포함, Hilt·lifecycle·`:core:testing` 없음) | 여러 Feature 가 같이 쓰는 Compose UI: 테마·공용 컴포넌트·그리기 자원(번들 그림·글꼴). 화면·ViewModel 은 두지 않는다 |
| Lint | `lint` (`:lint`) | 없음 (Kotlin JVM) | 이 앱의 Android Lint 커스텀 규칙 |

- **Repository 인터페이스**: `:core:data` 의 공개 `interface`. 입출력은 `:core:model` 값 타입과 `Flow`·`suspend` 함수다. `Context`·`Cursor` 같은 Android 프레임워크 타입을 내놓지 않는다.
- **구현**: `internal class` 라 다른 모듈에서 보이지 않는다. 이름은 방식을 드러낸다(`InMemoryGreetingRepository`, `RoomNoteRepository`). `di/DataModule.kt` 의 `@Binds`(`@InstallIn(SingletonComponent::class)`)로 인터페이스에 연결한다.
- **부수효과 라이브러리**(Room·DataStore·WorkManager·CameraX·Play 서비스·Firebase·결제 등, 목록은 `build-logic/convention/src/main/kotlin/harness/ModuleBoundaries.kt` 의 `sideEffectGroups`)는 데이터 레이어 모듈에서만 의존한다. 앱에 맞게 목록을 늘리거나 줄인다.
- **테스트 더블**: `:core:testing` 의 `Test<Name>Repository`. 값을 직접 넣는 함수와 호출 기록을 둔다. 테스트에서 Hilt 없이 생성자로 넣는다.
- **미리 보기**: `<Name>Screen` 은 상태와 콜백만 받으므로 Feature 모듈 안에서 샘플 UiState 로 `@Preview` 를 만든다. 테스트 더블이 필요 없어 Feature 모듈이 `:core:testing` 에 의존하지 않는다.
- **UI 라이브러리**: 도메인 값(`:core:model`)·데이터 레이어(`:core:data`)·부수효과 라이브러리에 의존하지 않는다. 그릴 값은 Feature 가 UI 라이브러리의 타입이나 기본 타입으로 바꿔 인자로 넘긴다. 그리기 자원 디코딩은 CONVENTIONS §2 "UI 쪽 그리기 자원 디코딩"대로 한다.
- **`:core:model`**: JVM 모듈이라 Android·Compose 를 쓸 수 없고, 다른 모듈에 의존하지 않는다. 여러 Repository 가 함께 쓰는 값 타입과 순수 규칙을 둔다.
- 여러 ViewModel 이 같이 쓰는 비즈니스 로직이 생기면 구글 가이드의 도메인 레이어(UseCase)를 `:core:domain` 으로 더한다. 필요해지기 전에는 만들지 않는다.
- 템플릿이 만든 `:feature:home` 과 `Greeting`·`GreetingRepository` 는 구조를 보여 주는 시작점이다. 앱에 맞는 화면·타입이 생기면 바꾸거나 지운다.

### 의존 규칙
`build-logic` 의 `ModuleBoundaries.kt` 가 Gradle 구성 단계에서 검사한다. 위반이 있으면 build·test·lint 어느 것도 돌지 않는다.

| from ↓ / to → | `:feature:*` | `:core:data` 등 | `:core:model` | `:core:testing` | UI 라이브러리 |
|---|---|---|---|---|---|
| `:app` | ✅ | ✅ | ✅ | 테스트 설정에서만 | ✅ |
| `:feature:*` | ❌ | ✅ | ✅ | 테스트 설정에서만 | ✅ |
| `:core:data` 등 | ❌ | ✅ | ✅ | 테스트 설정에서만 | ❌ (리뷰) |
| `:core:model` | ❌ | ❌ | — | ❌ | ❌ |
| `:core:testing` | ❌ | ✅ | ✅ | — | ❌ (리뷰) |
| UI 라이브러리 | ❌ | ❌ (`:core:data`. 그 밖의 데이터 레이어 모듈은 리뷰) | ❌ | 테스트 설정에서만 | ✅ (다른 UI 라이브러리) |

- `:lint` 는 `lintChecks` 로만 연결한다.
- 부수효과 라이브러리는 `:feature:*`, `:core:model`, UI 라이브러리에서 의존하지 않는다.
- UI 라이브러리는 `harness.android.library.compose` 를 적용한 것으로 알아본다 (경로는 앱마다 다르다).
- 데이터 레이어와 `:core:testing` 은 UI 라이브러리를 쓰지 않는다. Repository 는 그리기 타입(`ImageBitmap` 등)을 내놓지 않는다 (리뷰).
<!-- >>> no-network -->
- 네트워크 라이브러리(OkHttp·Retrofit·Ktor·Volley·gRPC)는 어느 모듈에도 넣지 않는다 (docs/PRODUCT.md §2).
<!-- <<< no-network -->
- Feature 는 데이터 레이어 저장 모듈(`:core:database` 등)을 직접 쓰지 않고 `:core:data` 의 Repository 를 거친다 (리뷰).

### 빌드 설정
- 공통 설정은 `build-logic/convention` 의 convention plugin 과 `AndroidConfig`(compileSdk 37.2, targetSdk 37, minSdk __MIN_SDK__, Java 17)에서만 바꾼다. minSdk 는 26 이상이다 (적응형 아이콘이 API 26 부터 동작한다). 모듈의 `build.gradle.kts` 에는 convention plugin 적용, `namespace`, 의존성만 적는다.
- 버전은 `gradle/libs.versions.toml` 한 곳에 둔다. 모듈 목록은 `settings.gradle.kts` 다.
- Kotlin 은 AGP 에 내장된 Kotlin 지원으로 컴파일한다 (`org.jetbrains.kotlin.android` 플러그인을 쓰지 않는다).
- 로컬 단위 테스트는 debug 변형에서만 돈다. release 로 같은 테스트를 한 번 더 돌리지 않는다.
- Android Lint: 커스텀 규칙(`:lint`)은 모두 ERROR 이고 위반이 있으면 `make lint`(Android Lint 만은 `make android-lint`)가 실패한다. 버전 알림 검사(`GradleDependency` 등)는 끈다 (Dependabot 이 맡는다).
- 앱 아이콘: 템플릿이 넣은 임시 적응형 아이콘(`app/src/main/res/mipmap-anydpi/ic_launcher.xml` + `drawable/ic_launcher_foreground.xml` + `values/colors.xml` 의 `ic_launcher_background`)이다. 출시 전에 실제 아이콘으로 바꾼다 (docs/DEVELOPMENT_PLAN.md).
- 서명: debug 빌드는 Android 디버그 키로 자동 서명한다. release 서명(업로드 키)은 출시 준비 때 정한다 (docs/DEVELOPMENT_PLAN.md).

## 3. 모듈 추가 방법
소스 경로의 `<패키지 경로>` 는 앱 패키지(`__PACKAGE__`)를 디렉터리로 펼친 것이다.

### Repository 추가 (예: UserPreferences)
1. 필요한 값 타입을 `:core:model` 에 둔다.
2. `:core:data` 에 `interface UserPreferencesRepository`, `internal class` 구현, `di/DataModule.kt` 에 `@Binds` 를 더한다.
3. 저장소 라이브러리(DataStore 등)가 필요하면 `gradle/libs.versions.toml` 에 추가하고 데이터 레이어 모듈에서만 의존한다.
4. `:core:testing` 에 `TestUserPreferencesRepository`, `:core:data` 의 `src/test` 에 구현의 순수 로직 테스트를 둔다.
5. `make test`.

### Core 모듈 추가 (예: database)
1. `settings.gradle.kts` 에 `include(":core:database")`.
2. `core/database/build.gradle.kts`:
   ```kotlin
   plugins {
       alias(libs.plugins.harness.android.library)
       alias(libs.plugins.harness.hilt)
   }

   android {
       namespace = "__PACKAGE__.core.database"
   }
   ```
   Hilt 바인딩을 두지 않는 모듈은 `harness.hilt` 를 빼고, Android 가 필요 없는 순수 Kotlin 모듈은 `harness.jvm.library` 를 쓴다.
3. 소스는 `core/database/src/main/kotlin/<패키지 경로>/core/database/`, 테스트는 `src/test/kotlin/…` 에 둔다.
4. 쓰는 데이터 레이어 모듈(`:core:data`)의 `dependencies` 에 `implementation(project(":core:database"))`.
5. `make test`.

### UI 라이브러리 모듈 추가 (예: designsystem)
여러 Feature 가 같은 테마·컴포넌트·그리기 자원을 쓰게 될 때 더한다. 화면·ViewModel 이 있으면 Feature 다.
1. `settings.gradle.kts` 에 `include(":core:designsystem")`.
2. `core/designsystem/build.gradle.kts`:
   ```kotlin
   plugins {
       alias(libs.plugins.harness.android.library.compose)
   }

   android {
       namespace = "__PACKAGE__.core.designsystem"
   }
   ```
   `:core:model`·`:core:data`·부수효과 라이브러리는 의존하지 않는다 (모듈 경계 검사).
3. 소스는 `core/designsystem/src/main/kotlin/<패키지 경로>/core/designsystem/`, 그림·글꼴은 `src/main/res/`, 순수 로직 테스트는 `src/test/kotlin/…` 에 둔다.
4. 쓰는 Feature(와 테마를 거는 `:app`)의 `dependencies` 에 `implementation(project(":core:designsystem"))`.
5. `make test`.

### Feature 추가 (예: onboarding)
1. `settings.gradle.kts` 에 `include(":feature:onboarding")`.
2. `feature/onboarding/build.gradle.kts`:
   ```kotlin
   plugins {
       alias(libs.plugins.harness.android.feature)
   }

   android {
       namespace = "__PACKAGE__.feature.onboarding"
   }

   dependencies {
       implementation(project(":core:data"))
   }
   ```
3. `src/main/kotlin/<패키지 경로>/feature/onboarding/` 에 `OnboardingUiState`, `OnboardingViewModel`, `OnboardingScreen.kt`(`OnboardingRoute` + `OnboardingScreen` + `@Preview`). `src/test/kotlin/…` 에 ViewModel 테스트.
4. `app/build.gradle.kts` 의 `dependencies` 에 `implementation(project(":feature:onboarding"))` 를 더하고 `MainActivity` 에서 연결한다 (화면이 늘면 Navigation 을 `:app` 에 둔다).
5. `make test`.

### UI 테스트 추가
UI 테스트(기기에서 도는 `androidTest`)는 처음에 만들지 않는다. 화면 연결·이동처럼 ViewModel 테스트로 볼 수 없는 흐름을 확인해야 할 때 더한다. 의존성(Compose UI Test, AndroidX Test)과 `testInstrumentationRunner` 는 convention plugin 이 `:app`·`:feature:*`·UI 라이브러리에 미리 넣어 둔다.
1. `<모듈>/src/androidTest/kotlin/<패키지 경로>/…` 에 테스트를 둔다. 상태와 콜백만 받는 `<Name>Screen` 을 `createComposeRule()` 로 띄운다:
   ```kotlin
   class HomeScreenTest {
       @get:Rule
       val composeTestRule = createComposeRule()

       @Test
       fun waveButtonCallsCallback() {
           var clicked = false
           composeTestRule.setContent {
               HomeScreen(uiState = HomeUiState.Ready(title = "앱", message = "환영합니다"), onWaveClick = { clicked = true })
           }

           composeTestRule.onNodeWithText("인사하기").performClick()

           assertTrue(clicked)
       }
   }
   ```
2. 기기나 에뮬레이터를 연결하고 `make android-test` (`connectedDebugAndroidTest`). `make test`·CI 에는 들어가지 않으므로 바꾼 UI 테스트는 직접 돌리고 결과를 PR 본문 "검증 · 리뷰"에 적는다.
- 테스트 함수 이름은 camelCase 로 짓는다. 기기에서 도는 코드는 DEX 로 바뀌는데, minSdk 30 미만에서는 공백이 든 이름을 쓸 수 없다.
- 요소는 보이는 글자(`onNodeWithText`)나 `Modifier.testTag` 로 찾는다.
- 화면 로직은 ViewModel 테스트가 맡는다 (CONVENTIONS §3).

## 4. 확정된 기술 결정
앱마다 다르므로 프로젝트 문서 [docs/PRODUCT.md](../PRODUCT.md) §2 에 있다.
