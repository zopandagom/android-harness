plugins {
    alias(libs.plugins.harness.android.library)
}

android {
    namespace = "__PACKAGE__.core.testing"
}

// 테스트 더블과 테스트 규칙. 테스트 설정(testImplementation 등)에서만 의존한다 (모듈 경계 검사가 막는다).
dependencies {
    api(project(":core:data"))
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
