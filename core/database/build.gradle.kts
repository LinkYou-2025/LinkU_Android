plugins {
    alias(libs.plugins.linku.android.library)
    alias(libs.plugins.linku.android.hilt)
}

android {
    namespace = "com.linku.core.database"
}

ksp {
    // Room 스키마 JSON을 내보내 마이그레이션 검증/이력 관리에 사용
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
