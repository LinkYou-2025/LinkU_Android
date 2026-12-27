import com.android.build.api.variant.BuildConfigField
import org.gradle.api.provider.Provider

plugins {
    alias(libs.plugins.linku.android.feature)
}

@Suppress("UNCHECKED_CAST")
val linkuConfigProviders =
    rootProject.extra["linkuConfigProviders"] as Map<String, Provider<String>>

@Suppress("UNCHECKED_CAST")
val linkuBuildConfigString =
    rootProject.extra["linkuBuildConfigString"] as
        (Provider<String>) -> Provider<BuildConfigField<String>>

val releaseServerHostProvider = linkuConfigProviders.getValue("SERVER_HOST")
val debugServerHostProvider = linkuConfigProviders.getValue("DEV_SERVER_HOST")

android {
    namespace = "com.linku.file.presentation"

    buildFeatures {
        buildConfig = true
    }
}

androidComponents {
    onVariants { variant ->
        val serverHostProvider = if (variant.buildType == "debug") {
            debugServerHostProvider
        } else {
            releaseServerHostProvider
        }
        variant.buildConfigFields?.put(
            "SERVER_HOST",
            linkuBuildConfigString(serverHostProvider)
        )
    }
}

dependencies {
    implementation(project(":feature:file:domain"))
    testImplementation(testFixtures(project(":core:domain")))
    testImplementation(testFixtures(project(":feature:file:domain")))
    androidTestImplementation(testFixtures(project(":core:domain")))
    androidTestImplementation(testFixtures(project(":feature:file:domain")))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.navigation.compose)

    // Coil
    implementation(libs.coil3.coil.compose)
    runtimeOnly(libs.coil.svg)

    // lazy grid
    implementation(libs.grid)

    // Paging
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)

    // Retrofit
    implementation(libs.retrofit2)
}
