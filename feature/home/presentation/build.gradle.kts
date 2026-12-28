plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.home.presentation"
}

dependencies {
    testImplementation(testFixtures(project(":core:domain")))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // paging
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
}
