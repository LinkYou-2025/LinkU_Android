import com.linku.convention.libs
import com.linku.convention.library
import com.linku.convention.version
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * 도메인 모듈을 Android 의존이 없는 순수 Kotlin 모듈로 설정하는 플러그인입니다.
 *
 * Android 플러그인을 적용하지 않으므로 도메인 코드가 Android API를 참조하면 컴파일이 실패합니다.
 */
class JvmDomainConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")

        // Android 모듈이 도메인의 바이트코드를 읽을 수 있도록 대상 버전을 맞춤
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.toVersion(libs.version("javaTarget"))
            targetCompatibility = JavaVersion.toVersion(libs.version("javaTarget"))
        }
        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions.jvmTarget.set(JvmTarget.fromTarget(libs.version("kotlinJvmTarget")))
        }

        dependencies {
            "implementation"(libs.library("kotlinx-coroutines-core"))
            "implementation"(libs.library("javax-inject"))

            "testImplementation"(libs.library("junit"))
            "testImplementation"(libs.library("kotlinx-coroutines-test"))
        }
        Unit
    }
}
