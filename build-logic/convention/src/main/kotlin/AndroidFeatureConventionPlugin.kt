import com.linku.convention.libs
import com.linku.convention.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * 기능의 화면 모듈에 라이브러리, Compose, Hilt 설정과 공통 의존성을 한 번에 적용하는 플러그인입니다.
 *
 * 한 기능에서만 쓰는 의존성은 해당 모듈의 빌드 파일에 선언합니다.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("linku.android.library")
        pluginManager.apply("linku.android.compose")
        pluginManager.apply("linku.android.hilt")

        dependencies {
            "implementation"(project(":core:domain"))
            "implementation"(project(":core:design-system"))
            "implementation"(project(":core:navigation"))
            "implementation"(project(":core:presentation"))

            "implementation"(libs.library("androidx-core-ktx"))
            "implementation"(libs.library("androidx-activity-compose"))
            "implementation"(libs.library("androidx-lifecycle-runtime-ktx"))
            "implementation"(libs.library("androidx-lifecycle-viewmodel-ktx"))
            "implementation"(libs.library("androidx-navigation3-runtime"))
            "implementation"(libs.library("androidx-hilt-lifecycle-viewmodel-compose"))

            "testImplementation"(libs.library("junit"))
            "testImplementation"(libs.library("kotlinx-coroutines-test"))
        }
        Unit
    }
}
