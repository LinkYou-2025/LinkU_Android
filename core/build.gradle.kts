plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.hilt)
}

android {
    namespace = "com.linku.core"

    buildFeatures {
        buildConfig = true
    }
    testOptions {
        // 단위 테스트에서 android.util.Log 같은 프레임워크 호출이 예외 대신 기본값을 돌려주게 함.
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    api(project(":core:navigation"))

    // ✅ Retrofit2 & OkHttp 추가 (버전은 app 모듈과 동일한 libs 사용)
    implementation(libs.retrofit2)
    implementation(libs.retrofit2.converter.gson)
    implementation(libs.okhttp) // OkHttp

    // ✅ Gson (Retrofit gson converter에서 필요)
    implementation(libs.gson)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Hilt
    implementation(libs.androidx.hilt.navigation)

    implementation(libs.androidx.datastore.preferences)

    //Paging3
    implementation(libs.paging.runtime)
}
