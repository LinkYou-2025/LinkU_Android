plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.hilt)
}

android {
    namespace = "com.linku.core"
}

dependencies {
    api(project(":core:domain"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(testFixtures(project(":core:domain")))
}
