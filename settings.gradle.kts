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
include(":core:data")
include(":core:database")
include(":core:design-system")
include(":core:domain")
include(":core:navigation")
include(":core:presentation")
include(":feature:curation:data")
include(":feature:curation:domain")
include(":feature:curation:presentation")
include(":feature:file:data")
include(":feature:file:domain")
include(":feature:file:presentation")
include(":feature:home:presentation")
include(":feature:link:domain")
include(":feature:link:presentation")
include(":feature:login:domain")
include(":feature:login:presentation")
include(":feature:mypage:domain")
include(":feature:mypage:presentation")
include(":feature:search:data")
include(":feature:search:domain")
include(":feature:search:presentation")
include(":feature:splash:domain")
include(":feature:splash:presentation")
include(":shell")
