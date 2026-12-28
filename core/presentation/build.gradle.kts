plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.compose)
}

android {
    namespace = "com.linku.core.presentation"
}

dependencies {
    implementation(project(":core:domain"))

    implementation(libs.androidx.core.ktx)

    // BaseViewModel과 생명주기에 맞춘 이벤트 수집
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
