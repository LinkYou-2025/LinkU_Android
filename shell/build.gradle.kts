plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.compose)
    alias(libs.plugins.linku.android.hilt)
}

android {
    namespace = "com.linku.shell"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    // MainActivity의 XML 테마가 Theme.Material3.Light.NoActionBar를 상속합니다.
    implementation(libs.material)
    implementation(libs.androidx.navigation.compose)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    implementation(libs.gson)

    // 의존성 정의
    implementation(project(":feature:login:presentation"))
    implementation(project(":feature:home:presentation"))
    implementation(project(":feature:file:presentation"))
    implementation(project(":feature:curation:presentation"))
    implementation(project(":feature:link:presentation"))
    implementation(project(":feature:search:presentation"))
    implementation(project(":feature:mypage:presentation"))
    implementation(project(":feature:splash:presentation"))
    implementation(project(":feature:file:domain"))
    implementation(project(":feature:search:domain"))
    implementation(project(":core:domain"))
    implementation(project(":core:design-system"))
    implementation(project(":core:navigation"))
    implementation(project(":core:presentation"))

    // SharedPreference
    implementation(libs.preference.ktx)

    // Hilt
    implementation(libs.androidx.hilt.navigation)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.kotlinx.coroutines.android)

    // 통합 앱의 파일·큐레이션 이미지 요청이 다른 기능의 Coil 3 로더에 의존하지 않도록 합니다.
    runtimeOnly(libs.coil.network.okhttp)
}
