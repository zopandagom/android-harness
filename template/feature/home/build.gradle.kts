plugins {
    alias(libs.plugins.harness.android.feature)
}

android {
    namespace = "__PACKAGE__.feature.home"
}

dependencies {
    implementation(project(":core:data"))
}
