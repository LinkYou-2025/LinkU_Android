plugins {
    alias(libs.plugins.linku.jvm.domain)
    // 여러 도메인 모듈의 테스트가 함께 쓰는 대역을 제공합니다.
    `java-test-fixtures`
}

dependencies {
    // 저장소 계약의 반환 타입에 PagingData가 드러납니다.
    api(libs.paging.common)

    testFixturesImplementation(libs.kotlinx.coroutines.core)
    // 여러 모듈이 함께 쓰는 Main 디스패처 규칙에 필요합니다.
    testFixturesImplementation(libs.kotlinx.coroutines.test)
    testFixturesImplementation(libs.junit)
}
