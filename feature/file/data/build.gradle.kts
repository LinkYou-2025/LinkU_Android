plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.hilt)
}

android {
    namespace = "com.linku.file.data"
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(project(":feature:file:domain"))
    implementation(project(":core:domain"))
    implementation(project(":core:data"))

    implementation(libs.retrofit2)
    implementation(libs.moshi.kotlin)
    ksp(libs.moshi.kotlin.codegen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.paging.runtime)

    testImplementation(testFixtures(project(":core:domain")))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
