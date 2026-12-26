plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.compose)
}

android {
    namespace = "com.linku.core.designsystem"
}

dependencies {
    // 공개 표현 매핑의 수신자와 목록 원소가 도메인 모델입니다.
    api(project(":core:domain"))

    implementation(libs.androidx.core.ktx)

    // 링크 카드의 도메인 로고는 Coil 2의 AsyncImage로 표시합니다.
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
}
