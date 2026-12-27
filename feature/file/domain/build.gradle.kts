plugins {
    alias(libs.plugins.linku.jvm.domain)
    // 파일 화면의 단위 테스트와 계측 테스트가 함께 쓰는 대역을 제공합니다.
    `java-test-fixtures`
}

dependencies {
    implementation(project(":core:domain"))

    testFixturesImplementation(project(":core:domain"))
    testFixturesImplementation(libs.kotlinx.coroutines.core)
}
