import com.android.build.api.dsl.ApplicationExtension
import com.linku.convention.configureKotlinAndroid
import com.linku.convention.libs
import com.linku.convention.version
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** 앱 모듈에 공통 SDK, Java, Kotlin 설정과 Timber를 적용하는 플러그인입니다. */
class AndroidApplicationConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = libs.version("targetSdk").toInt()
        }
    }
}
