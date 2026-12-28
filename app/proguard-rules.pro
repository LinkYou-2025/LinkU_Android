# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Kakao SDK models are accessed reflectively in optimized builds.
# https://developers.kakao.com/docs/ko/android/getting-started
-keep class com.kakao.sdk.**.model.* { <fields>; }

# Optional TLS providers referenced by OkHttp and the Kakao SDK.
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.*
-dontwarn org.openjsse.**

# 저장된 화면 기록은 키의 클래스 이름으로 복원된다. 이름이 바뀌면 업데이트한 뒤 기록을 복원하지 못한다.
-keepnames class * implements androidx.navigation3.runtime.NavKey
