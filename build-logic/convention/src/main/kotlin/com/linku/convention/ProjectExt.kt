package com.linku.convention

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

/** 컨벤션 플러그인에서 사용하는 프로젝트의 버전 카탈로그입니다. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/**
 * 버전 카탈로그에서 라이브러리를 찾습니다.
 *
 * @param alias `libs.versions.toml`에 선언한 라이브러리 별칭
 * @return 해당 라이브러리의 의존성 좌표
 */
internal fun VersionCatalog.library(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).get()

/**
 * 버전 카탈로그에서 버전 문자열을 찾습니다.
 *
 * @param alias `libs.versions.toml`에 선언한 버전 별칭
 * @return 해당 별칭의 버전 문자열
 */
internal fun VersionCatalog.version(alias: String): String =
    findVersion(alias).get().requiredVersion
