plugins {
    alias(libs.plugins.linku.android.library)
}

android {
    namespace = "com.linku.core.presentation"
}

dependencies {
    implementation(libs.androidx.core.ktx)
}
