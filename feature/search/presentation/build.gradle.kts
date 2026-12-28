plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.search.presentation"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":feature:search:domain"))
    testImplementation(testFixtures(project(":core:domain")))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // 검색 결과의 도메인 로고는 Coil 2의 AsyncImage로 표시합니다.
    implementation(libs.coil.compose)

    // paging
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
}
