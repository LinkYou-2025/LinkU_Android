plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.home.presentation"
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.navigation.runtime.ktx)
    implementation(libs.androidx.navigation.compose)

    // paging
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
}
