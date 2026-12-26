plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.compose)
}

android {
    // 기본 src/ 소스 세트만 사용해 각 하위 기능의 소스를 본체와 분리합니다.
    namespace = "com.linku.feature"
}

dependencies {
    // 하위 기능은 본체를 통해 모델과 디자인 API를 함께 사용합니다.
    api(project(":core"))
    api(project(":design"))

    implementation(libs.coil.compose)

    testImplementation(libs.junit)
}
