import com.android.build.api.dsl.CommonExtension
import com.linku.convention.libs
import com.linku.convention.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

/**
 * Compose 컴파일러와 공통 Compose 의존성을 적용하는 플러그인입니다.
 *
 * Android 확장이 먼저 있어야 하므로 앱 또는 라이브러리 플러그인 뒤에 적용합니다.
 */
class AndroidComposeConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        extensions.getByType<CommonExtension>().buildFeatures.compose = true

        dependencies {
            // 화면 구성
            "implementation"(platform(libs.library("androidx-compose-bom")))
            "implementation"(libs.library("androidx-ui"))
            "implementation"(libs.library("androidx-ui-graphics"))
            "implementation"(libs.library("androidx-ui-tooling-preview"))
            "implementation"(libs.library("androidx-compose-foundation"))
            "implementation"(libs.library("androidx-material3"))
            "debugImplementation"(libs.library("androidx-ui-tooling"))

            // Compose 계측 테스트
            "androidTestImplementation"(platform(libs.library("androidx-compose-bom")))
            "androidTestImplementation"(libs.library("androidx-ui-test-junit4"))
            "androidTestImplementation"(libs.library("androidx-junit"))
            "androidTestImplementation"(libs.library("androidx-espresso-core"))
            "debugImplementation"(libs.library("androidx-ui-test-manifest"))
        }
        Unit
    }
}
