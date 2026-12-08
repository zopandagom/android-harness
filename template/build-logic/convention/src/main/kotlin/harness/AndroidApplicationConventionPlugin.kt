package harness

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HostTestBuilder
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** :app — 유일한 조립 지점. Hilt 그래프의 루트(Application)와 Activity 를 둔다. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        extensions.configure<ApplicationExtension> {
            compileSdk {
                version = release(AndroidConfig.COMPILE_SDK) { minorApiLevel = AndroidConfig.COMPILE_SDK_MINOR }
            }
            defaultConfig {
                minSdk = AndroidConfig.MIN_SDK
                targetSdk = AndroidConfig.TARGET_SDK
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = AndroidConfig.JAVA_VERSION
                targetCompatibility = AndroidConfig.JAVA_VERSION
            }
            buildFeatures { compose = true }
            lint { configureHarnessLint() }
        }
        // 로컬 단위 테스트는 debug 변형에서만 돈다 (release 로 같은 테스트를 한 번 더 돌리지 않는다)
        extensions.configure<ApplicationAndroidComponentsExtension> {
            beforeVariants(selector().withBuildType("release")) {
                it.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
            }
        }
        addComposeDependencies()
        dependencies { add("lintChecks", project(":lint")) }
        enforceModuleBoundaries()
    }
}
