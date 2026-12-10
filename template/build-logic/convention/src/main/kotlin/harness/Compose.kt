package harness

import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Compose 를 쓰는 모듈(:app, :feature:*, UI 라이브러리)의 공통 의존성. UI 테스트(androidTest) 의존성도 미리 둔다. */
internal fun Project.addComposeDependencies() {
    dependencies {
        val bom = libs.library("androidx-compose-bom")
        add("implementation", platform(bom))
        add("androidTestImplementation", platform(bom))
        add("implementation", libs.library("androidx-compose-material3"))
        add("implementation", libs.library("androidx-compose-ui-tooling-preview"))
        add("debugImplementation", libs.library("androidx-compose-ui-tooling"))
        add("androidTestImplementation", libs.library("androidx-compose-ui-test-junit4"))
        add("androidTestImplementation", libs.library("androidx-test-ext-junit"))
        add("androidTestImplementation", libs.library("androidx-test-runner"))
        add("debugImplementation", libs.library("androidx-compose-ui-test-manifest"))
    }
}
