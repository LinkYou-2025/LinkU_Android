import com.android.build.api.dsl.LibraryExtension
import com.linku.convention.configureKotlinAndroid
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Android 라이브러리 모듈에 공통 SDK, Java, Kotlin 설정과 Timber를 적용하는 플러그인입니다. */
class AndroidLibraryConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
        }
    }
}
