plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.link.presentation"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":feature:link:domain"))
    testImplementation(testFixtures(project(":core:domain")))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.navigation.runtime.ktx)
    implementation(libs.androidx.navigation.compose)

    // Coil
    implementation(libs.coil3.coil.compose)
    // 기본 ImageLoader가 ServiceLoader를 통해 요청 시점에 로드합니다.
    runtimeOnly(libs.coil.network.okhttp)
    runtimeOnly(libs.coil.svg)
}
