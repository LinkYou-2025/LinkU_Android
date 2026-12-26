plugins {
    alias(libs.plugins.linku.jvm.domain)
}

dependencies {
    implementation(project(":core:domain"))

    testImplementation(testFixtures(project(":core:domain")))
}
