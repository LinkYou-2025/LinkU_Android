plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.compose)
}

android {
    namespace = "com.linku.design"
}

dependencies {
    // 공개 표현 매핑의 수신자와 목록 원소가 core 모델입니다.
    api(project(":core"))

    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
