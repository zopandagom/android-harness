plugins {
    alias(libs.plugins.harness.android.application)
    alias(libs.plugins.harness.hilt)
}

android {
    namespace = "__PACKAGE__"
    defaultConfig {
        applicationId = "__PACKAGE__"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":feature:home"))
    implementation(project(":core:data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
