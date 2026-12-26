pluginManagement {
    // 모듈 공통 설정을 담은 컨벤션 플러그인
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = java.net.URI(providers.gradleProperty("KAKAO_MAVEN_URL").get()) }
    }
}

rootProject.name = "LinkU_Android"
include(":app")
include(":core")
include(":core:navigation")
include(":data")
include(":design")
include(":feature")
include(":feature:login")
include(":test:login")
include(":feature:home")
include(":feature:file")
include(":feature:curation")
include(":feature:link")
include(":feature:search")
include(":feature:splash")
include(":shell")
include(":feature:mypage")
include(":test:curation")
include(":test:mypage")
include(":test:home")
include(":test:file")
