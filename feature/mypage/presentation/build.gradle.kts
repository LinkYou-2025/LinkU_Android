plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.mypage.presentation"
}

dependencies {
    implementation(project(":feature:mypage:domain"))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    // AI 요약 링크 목록의 커서 페이징 및 Compose 연동
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
}
