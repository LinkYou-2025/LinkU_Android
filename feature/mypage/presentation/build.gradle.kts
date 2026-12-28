plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.mypage.presentation"

    testOptions {
        // 알림 허용 여부를 묻는 Android API가 기본값을 돌려주게 함
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(project(":feature:mypage:domain"))
    testImplementation(testFixtures(project(":core:domain")))
    androidTestImplementation(testFixtures(project(":core:domain")))
    androidTestImplementation(libs.androidx.navigation.testing)

    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    // AI 요약 링크 목록의 커서 페이징 및 Compose 연동
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
}
