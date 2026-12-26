plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.curation"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Coil
    implementation(libs.coil3.coil.compose)
    runtimeOnly(libs.coil.svg)

    // ConstraintLayout for Compose
    implementation(libs.androidx.constraintlayout.compose)
}
