package harness

import com.android.build.api.dsl.Lint
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

/** 모든 모듈이 같이 쓰는 빌드 설정. 개별 build.gradle.kts 에서 덮어쓰지 않고 여기서만 바꾼다. */
internal object AndroidConfig {
    const val COMPILE_SDK = 37
    const val COMPILE_SDK_MINOR = 2
    const val TARGET_SDK = 37
    const val MIN_SDK = __MIN_SDK__
    val JAVA_VERSION = JavaVersion.VERSION_17
}

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

/** Android Lint 공통 설정. 커스텀 규칙(:lint)은 ERROR 라 위반이 있으면 make lint 가 실패한다. */
internal fun Lint.configureHarnessLint() {
    abortOnError = true
    checkReleaseBuilds = false
    // 버전 알림은 Dependabot 이 맡는다
    disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
}
