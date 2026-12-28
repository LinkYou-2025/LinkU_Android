import com.android.build.api.variant.BuildConfigField
import org.gradle.api.provider.Provider

plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.hilt)
}

@Suppress("UNCHECKED_CAST")
val linkuConfigProviders =
    rootProject.extra["linkuConfigProviders"] as Map<String, Provider<String>>

@Suppress("UNCHECKED_CAST")
val linkuBuildConfigString =
    rootProject.extra["linkuBuildConfigString"] as
        (Provider<String>) -> Provider<BuildConfigField<String>>

// release(로컬/CI 공통)는 SERVER_DOMAIN/API_VERSION을,
// debug는 DEV_SERVER_DOMAIN/DEV_API_VERSION을 쓴다.
// 모두 local.properties(각자 로컬) 또는 환경 변수에서 읽어오며, 값 자체를 Gradle에 하드코딩하지 않는다.
val releaseServerBaseUrlProvider =
    linkuConfigProviders.getValue("SERVER_DOMAIN").flatMap { serverDomain ->
        linkuConfigProviders.getValue("API_VERSION").map { apiVersion ->
            "$serverDomain/$apiVersion/"
        }
    }

val debugServerBaseUrlProvider =
    linkuConfigProviders.getValue("DEV_SERVER_DOMAIN").flatMap { serverDomain ->
        linkuConfigProviders.getValue("DEV_API_VERSION").map { apiVersion ->
            "$serverDomain/$apiVersion/"
        }
    }

android {
    namespace = "com.linku.core.data"

    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

androidComponents {
    onVariants { variant ->
        val baseUrlProvider = if (variant.buildType == "debug") {
            debugServerBaseUrlProvider
        } else {
            releaseServerBaseUrlProvider
        }
        variant.buildConfigFields?.put(
            "SERVER_BASE_URL",
            linkuBuildConfigString(baseUrlProvider)
        )
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:database"))

    implementation(libs.androidx.core.ktx)

    // Retrofit2
    implementation(libs.retrofit2)
    implementation(libs.converter.moshi)
    // release 빌드에서도 심볼 해석이 되어야 해서 implementation으로 포함하고,
    // 실제 로깅 여부는 ServerApiModule에서 BuildConfig.DEBUG로 런타임 분기함.
    implementation(libs.okhttp.logging.interceptor)

    // JSON 변환
    implementation(libs.moshi.kotlin)
    ksp(libs.moshi.kotlin.codegen)
    implementation(libs.gson)
    // 다른 라이브러리가 전이로 가져오는 버전을 카탈로그의 버전으로 맞춥니다.
    implementation(libs.kotlinx.serialization.json)

    // datastore
    implementation(libs.androidx.datastore.preferences)

    // paging3
    implementation(libs.paging.runtime)

    // Firebase 분석과 FCM 토큰
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(testFixtures(project(":core:domain")))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
