package harness

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.ProjectDependency

/**
 * 모듈 경계 규칙 (docs/harness/ARCHITECTURE.md §2 "의존 규칙"). 모든 convention plugin 이 호출하고,
 * 위반이 있으면 Gradle 구성 단계에서 실패하므로 build·test·lint 어느 것도 돌지 않는다.
 * 의존하지 않은 모듈의 코드는 import 할 수 없으므로, 의존을 막으면 코드 경계도 막힌다.
 */

// 권한·저장·백그라운드 작업처럼 부수효과가 있는 라이브러리(group 접두어). 데이터 레이어(:core:* 중 :core:model·UI 라이브러리 밖)에서만 쓴다.
// 앱에 맞게 늘리거나 줄인다.
private val sideEffectGroups =
    listOf(
        "androidx.room",
        "androidx.datastore",
        "androidx.work",
        "androidx.camera",
        "androidx.health.connect",
        "com.google.android.gms",
        "com.google.firebase",
        "com.android.billingclient"
    )
// >>> no-network (new-app.sh --allow-network 이면 이 블록을 지운다)

// 서버 없음이 이 앱의 결정이다 (docs/PRODUCT.md §2). 네트워크 라이브러리는 어느 모듈에도 넣지 않는다.
private val networkGroups =
    listOf("com.squareup.okhttp3", "com.squareup.retrofit2", "io.ktor", "com.android.volley", "io.grpc")
// <<< no-network

private fun String.isTestConfiguration() = contains("test", ignoreCase = true)

/** 검사하는 모듈. UI 라이브러리(harness.android.library.compose)는 경로가 앱마다 달라 적용한 플러그인으로 알아본다. */
private class Module(val path: String, val isUiLibrary: Boolean)

internal fun Project.enforceModuleBoundaries() {
    afterEvaluate {
        val from = Module(path, isUiLibrary = plugins.hasPlugin(AndroidLibraryComposeConventionPlugin::class.java))
        val violations = mutableListOf<String>()
        configurations.forEach { configuration ->
            val name = configuration.name
            configuration.dependencies.forEach { dependency ->
                when (dependency) {
                    is ProjectDependency -> checkProjectDependency(from, name, dependency.path)?.let(violations::add)

                    is ExternalModuleDependency ->
                        checkExternalDependency(from, "${dependency.group}:${dependency.name}")?.let(violations::add)
                }
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "모듈 경계 위반 ($path). docs/harness/ARCHITECTURE.md §2 \"의존 규칙\"을 보세요:\n" +
                    violations.distinct().joinToString("\n") { "  - $it" }
            )
        }
    }
}

private fun checkProjectDependency(from: Module, configuration: String, to: String): String? = when {
    // 테스트 설정은 자기 모듈에 의존한다
    to == from.path -> null

    to == ":lint" -> if (configuration.startsWith("lint")) null else "$to ($configuration): :lint 는 lintChecks 로만 연결한다"

    to.startsWith(":feature:") && from.path != ":app" ->
        "$to: Feature 는 :app 만 의존한다 (Feature 끼리, core 에서 Feature 로 의존하지 않는다)"

    to == ":core:testing" && !configuration.isTestConfiguration() ->
        "$to ($configuration): 테스트 더블이 든 :core:testing 은 테스트 설정(testImplementation 등)에서만 의존한다"

    from.path == ":core:model" ->
        "$to: :core:model 은 순수 도메인 값 타입이라 다른 모듈에 의존하지 않는다"

    from.isUiLibrary && (to == ":core:model" || to == ":core:data") ->
        "$to: UI 라이브러리는 도메인 값·데이터 레이어에 의존하지 않는다. 그릴 값은 Feature 가 인자로 넘긴다"

    else -> null
}

private fun checkExternalDependency(from: Module, coordinate: String): String? = when {
    // >>> no-network
    networkGroups.any { coordinate.startsWith(it) } ->
        "$coordinate: 네트워크 라이브러리는 쓰지 않는다 (docs/PRODUCT.md §2)"

    // <<< no-network
    sideEffectGroups.any { coordinate.startsWith(it) } && from.isUiLibrary ->
        "$coordinate: 부수효과 라이브러리는 데이터 레이어(:core:data 등)에서만 쓴다. UI 라이브러리는 그릴 값을 인자로 받는다"

    sideEffectGroups.any { coordinate.startsWith(it) } && from.isFeatureOrModel() ->
        "$coordinate: 부수효과 라이브러리는 데이터 레이어(:core:data 등)에서만 쓴다. Feature 는 Repository 인터페이스에 의존한다"

    else -> null
}

private fun Module.isFeatureOrModel() = path.startsWith(":feature:") || path == ":core:model"
