pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "__APP_NAME__"

// 모듈 목록. 새 모듈은 여기에 추가한다 (docs/harness/ARCHITECTURE.md §3).
include(":app")
include(":feature:home")
include(":core:model")
include(":core:data")
include(":core:testing")
include(":lint")
