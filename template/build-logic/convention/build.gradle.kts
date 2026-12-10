import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "harness.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
}

// 모듈은 이 플러그인만 적용한다 (docs/harness/ARCHITECTURE.md §2 "모듈 종류").
gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.harness.android.application.get().pluginId
            implementationClass = "harness.AndroidApplicationConventionPlugin"
        }
        register("androidFeature") {
            id = libs.plugins.harness.android.feature.get().pluginId
            implementationClass = "harness.AndroidFeatureConventionPlugin"
        }
        register("androidLibrary") {
            id = libs.plugins.harness.android.library.asProvider().get().pluginId
            implementationClass = "harness.AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = libs.plugins.harness.android.library.compose.get().pluginId
            implementationClass = "harness.AndroidLibraryComposeConventionPlugin"
        }
        register("jvmLibrary") {
            id = libs.plugins.harness.jvm.library.get().pluginId
            implementationClass = "harness.JvmLibraryConventionPlugin"
        }
        register("hilt") {
            id = libs.plugins.harness.hilt.get().pluginId
            implementationClass = "harness.HiltConventionPlugin"
        }
    }
}
