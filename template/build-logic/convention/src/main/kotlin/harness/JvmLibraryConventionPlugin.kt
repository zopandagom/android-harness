package harness

import com.android.build.api.dsl.Lint
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** 순수 Kotlin(JVM) 모듈 (:core:model). Android·Compose 에 의존하지 않으므로 UI·부수효과 코드를 둘 수 없다. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("com.android.lint")

        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = AndroidConfig.JAVA_VERSION
            targetCompatibility = AndroidConfig.JAVA_VERSION
        }
        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions { jvmTarget.set(JvmTarget.fromTarget(AndroidConfig.JAVA_VERSION.toString())) }
        }
        extensions.configure<Lint> { configureHarnessLint() }
        dependencies {
            add("lintChecks", project(":lint"))
            add("testImplementation", libs.library("junit"))
        }
        enforceModuleBoundaries()
    }
}
