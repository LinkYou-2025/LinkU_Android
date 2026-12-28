import com.android.build.api.variant.BuildConfigField
import org.gradle.api.provider.Provider

plugins {
    alias(libs.plugins.linku.android.feature)
}

@Suppress("UNCHECKED_CAST")
val linkuConfigProviders =
    rootProject.extra["linkuConfigProviders"] as Map<String, Provider<String>>

@Suppress("UNCHECKED_CAST")
val linkuBuildConfigString =
    rootProject.extra["linkuBuildConfigString"] as
        (Provider<String>) -> Provider<BuildConfigField<String>>

val releaseGoogleWebClientIdProvider = linkuConfigProviders.getValue("GOOGLE_WEB_CLIENT_ID")
val debugGoogleWebClientIdProvider = linkuConfigProviders.getValue("DEV_GOOGLE_WEB_CLIENT_ID")

android {
    namespace = "com.linku.login.presentation"

    defaultConfig {
        // 로그인 흐름 테스트가 실제 ViewModel을 Hilt로 얻으므로 테스트용 Application으로 실행합니다.
        testInstrumentationRunner = "com.linku.login.presentation.HiltTestRunner"
    }

    buildFeatures {
        buildConfig = true
    }
}

androidComponents {
    onVariants { variant ->
        val googleWebClientIdProvider = if (variant.buildType == "debug") {
            debugGoogleWebClientIdProvider
        } else {
            releaseGoogleWebClientIdProvider
        }
        variant.buildConfigFields?.put(
            "GOOGLE_WEB_CLIENT_ID",
            linkuBuildConfigString(googleWebClientIdProvider)
        )
    }
}

dependencies {
    implementation(project(":feature:login:domain"))
    testImplementation(testFixtures(project(":core:domain")))
    androidTestImplementation(testFixtures(project(":core:domain")))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.tools.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    androidTestImplementation(libs.androidx.ui.test.android)
    androidTestImplementation(libs.androidx.compose.testing)
    androidTestImplementation(libs.androidx.navigation3.ui)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)

    implementation(libs.androidx.browser)

    // SharedPreference
    implementation(libs.preference.ktx)

    // Kakao
    implementation(libs.v2.common)
    implementation(libs.v2.auth)
    implementation(libs.v2.user)

    // 구글 로그인(Credential Manager)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.fragment.ktx)

    implementation(libs.kotlinx.coroutines.android)
}
