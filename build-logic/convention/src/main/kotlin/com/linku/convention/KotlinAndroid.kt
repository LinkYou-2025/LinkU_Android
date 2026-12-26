package com.linku.convention

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * 앱과 라이브러리 모듈이 공유하는 SDK, Java, Kotlin 설정과 Timber 의존성을 적용합니다.
 *
 * Kotlin은 AGP에 내장된 플러그인을 사용하므로 Kotlin Android 플러그인을 따로 적용하지 않습니다.
 *
 * @param extension 설정을 적용할 앱 또는 라이브러리 모듈의 Android 확장
 */
internal fun Project.configureKotlinAndroid(extension: CommonExtension) {
    extension.apply {
        compileSdk = libs.version("compileSdk").toInt()
        defaultConfig.minSdk = libs.version("minSdk").toInt()
        defaultConfig.testInstrumentationRunner = libs.version("testInstrumentationRunner")
        compileOptions.sourceCompatibility = JavaVersion.toVersion(libs.version("javaTarget"))
        compileOptions.targetCompatibility = JavaVersion.toVersion(libs.version("javaTarget"))
    }

    extensions.configure<KotlinAndroidProjectExtension> {
        compilerOptions.jvmTarget.set(JvmTarget.fromTarget(libs.version("kotlinJvmTarget")))
    }

    dependencies {
        "implementation"(libs.library("timber"))
    }
}
