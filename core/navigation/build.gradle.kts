plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.linku.core.navigation"
}

dependencies {
    // 소셜 가입의 키가 로그인 수단을 담습니다.
    implementation(project(":core:domain"))

    // 화면 키와 백스택, 항목별 ViewModel
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    testImplementation(libs.junit)
}
