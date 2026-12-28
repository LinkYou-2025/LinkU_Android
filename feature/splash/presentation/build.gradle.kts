plugins {
    alias(libs.plugins.linku.android.feature)
}

android {
    namespace = "com.linku.splash.presentation"
}

dependencies {
    implementation(project(":feature:splash:domain"))
    testImplementation(testFixtures(project(":core:domain")))
}
