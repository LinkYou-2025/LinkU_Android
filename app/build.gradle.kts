import com.android.build.api.variant.BuildConfigField
import org.gradle.api.provider.Provider
import java.util.Properties

plugins {
    alias(libs.plugins.linku.android.application)
    alias(libs.plugins.linku.android.compose)
    alias(libs.plugins.linku.android.hilt)

    // Add the Google services Gradle plugin
    id("com.google.gms.google-services")
}

@Suppress("UNCHECKED_CAST")
val linkuConfigProviders =
    rootProject.extra["linkuConfigProviders"] as Map<String, Provider<String>>

@Suppress("UNCHECKED_CAST")
val linkuBuildConfigString =
    rootProject.extra["linkuBuildConfigString"] as
        (Provider<String>) -> Provider<BuildConfigField<String>>

@Suppress("UNCHECKED_CAST")
val linkuManifestValue =
    rootProject.extra["linkuManifestValue"] as (Provider<String>) -> Provider<String>

val releaseKakaoNativeAppKeyProvider = linkuConfigProviders.getValue("KAKAO_NATIVE_APP_KEY")
val debugKakaoNativeAppKeyProvider = linkuConfigProviders.getValue("DEV_KAKAO_NATIVE_APP_KEY")
val releaseServerDomainProvider = linkuConfigProviders.getValue("SERVER_DOMAIN")
val debugServerDomainProvider = linkuConfigProviders.getValue("DEV_SERVER_DOMAIN")
val releaseServerHostProvider = linkuConfigProviders.getValue("SERVER_HOST")
val debugServerHostProvider = linkuConfigProviders.getValue("DEV_SERVER_HOST")

val keystoreProperties = Properties().apply {
    val file = rootProject.file("key.properties")
    if (file.exists()) load(file.inputStream())
}

android {
    namespace = "com.linku"

    defaultConfig {
        applicationId = "com.linku"
        versionCode = libs.versions.appVersionCode.get().toInt()
        versionName = libs.versions.appVersionName.get()
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        create("release") {
            storeFile = keystoreProperties.getProperty("storeFile")?.let { rootProject.file(it) }
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
            keystoreProperties.getProperty("storeType")?.let { storeType = it }
        }
    }

    buildTypes {
        debug {
            // release(com.linku)와 한 기기에 함께 설치할 수 있도록 debug만 패키지를 분리한다.
            // namespace는 R/BuildConfig 패키지가 깨지므로 바꾸지 않는다.
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    buildFeatures {
        buildConfig = true
    }
}

androidComponents {
    onVariants { variant ->
        val kakaoNativeAppKeyProvider = if (variant.buildType == "debug") {
            debugKakaoNativeAppKeyProvider
        } else {
            releaseKakaoNativeAppKeyProvider
        }
        variant.buildConfigFields?.put(
            "KAKAO_NATIVE_APP_KEY",
            linkuBuildConfigString(kakaoNativeAppKeyProvider)
        )
        val serverDomainProvider = if (variant.buildType == "debug") {
            debugServerDomainProvider
        } else {
            releaseServerDomainProvider
        }
        val serverHostProvider = if (variant.buildType == "debug") {
            debugServerHostProvider
        } else {
            releaseServerHostProvider
        }
        variant.buildConfigFields?.put(
            "SERVER_DOMAIN",
            linkuBuildConfigString(serverDomainProvider)
        )
        variant.buildConfigFields?.put(
            "SERVER_HOST",
            linkuBuildConfigString(serverHostProvider)
        )
        variant.manifestPlaceholders.put(
            "KAKAO_NATIVE_APP_KEY",
            linkuManifestValue(kakaoNativeAppKeyProvider)
        )
        variant.manifestPlaceholders.put(
            "SERVER_HOST",
            linkuManifestValue(serverHostProvider)
        )
    }
}

dependencies {
    // 앱 조립: 화면을 연결하고 Hilt 그래프를 만들기 위해 모든 모듈을 직접 의존합니다.
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:design-system"))
    implementation(project(":core:domain"))
    implementation(project(":core:navigation"))
    implementation(project(":core:presentation"))
    implementation(project(":feature:curation:data"))
    implementation(project(":feature:curation:domain"))
    implementation(project(":feature:curation:presentation"))
    implementation(project(":feature:file:data"))
    implementation(project(":feature:file:domain"))
    implementation(project(":feature:file:presentation"))
    implementation(project(":feature:home:presentation"))
    implementation(project(":feature:link:domain"))
    implementation(project(":feature:link:presentation"))
    implementation(project(":feature:login:domain"))
    implementation(project(":feature:login:presentation"))
    implementation(project(":feature:mypage:domain"))
    implementation(project(":feature:mypage:presentation"))
    implementation(project(":feature:search:data"))
    implementation(project(":feature:search:domain"))
    implementation(project(":feature:search:presentation"))
    implementation(project(":feature:splash:domain"))
    implementation(project(":feature:splash:presentation"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    // 앱 테마가 Theme.Material3.Light.NoActionBar를 상속합니다.
    implementation(libs.material)

    // 파일·큐레이션 이미지 요청이 다른 기능의 Coil 3 로더에 의존하지 않도록 합니다.
    runtimeOnly(libs.coil.network.okhttp)

    testImplementation(testFixtures(project(":core:domain")))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)
    androidTestImplementation(testFixtures(project(":core:domain")))

    // FCM
    // Import the Firebase BoM
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // When using the BoM, don't specify versions in Firebase dependencies
    implementation(libs.firebase.analytics)

    // 카카오 로그인
    // 매니페스트가 com.kakao.sdk.auth.AuthCodeHandlerActivity를 직접 선언하므로 :app 컴파일 클래스패스에 v2-auth가
    // 있어야 한다. login 기능의 implementation 의존은 :app에 전이되지 않아 release lintVital이
    // "AuthCodeHandlerActivity must extend android.app.Activity"로 실패했다.
    // AuthCodeHandlerActivity는 CustomTabLauncherActivity → AppCompatActivity를 상속한다. 상속 사슬을 lint가
    // 끝까지 따라가려면 :app 컴파일 클래스패스에 appcompat도 필요하다(모듈 분리 전에는 compose 의존으로 들어와 있었다).
    implementation(libs.androidx.appcompat)
    implementation(libs.v2.common)
    implementation(libs.v2.auth)
    implementation(libs.v2.user)
}
