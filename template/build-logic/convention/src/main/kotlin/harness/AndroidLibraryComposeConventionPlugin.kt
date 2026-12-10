package harness

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * UI 라이브러리 (:core:designsystem 등) — Compose 를 쓰지만 화면·ViewModel 이 없는 공용 UI 모듈.
 * 테마·공용 컴포넌트·그리기 자원을 둔다. Hilt·lifecycle·:core:testing 은 붙이지 않고,
 * :core:model·:core:data 와 부수효과 라이브러리에 의존하지 않는다 (ModuleBoundaries.kt).
 */
class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(AndroidLibraryConventionPlugin::class.java)
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        extensions.configure<LibraryExtension> {
            buildFeatures { compose = true }
        }
        addComposeDependencies()
    }
}
