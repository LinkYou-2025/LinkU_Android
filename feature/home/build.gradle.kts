plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.home"
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.navigation.runtime.ktx)
    implementation(libs.androidx.navigation.compose)

    // Retrofit2
    implementation(libs.retrofit2)
    implementation(libs.retrofit2.converter.gson)
    implementation(libs.converter.moshi)
    implementation(libs.moshi.kotlin)

    // paging
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
}
