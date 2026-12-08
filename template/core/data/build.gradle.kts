plugins {
    alias(libs.plugins.harness.android.library)
    alias(libs.plugins.harness.hilt)
}

android {
    namespace = "__PACKAGE__.core.data"
}

dependencies {
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
