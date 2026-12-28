package com.linku

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.kakao.sdk.common.KakaoSdk
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class MainApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        // 릴리스에는 등록된 Tree가 없어 로그가 출력되지 않음. 다른 초기화의 로그도 남도록 가장 먼저 등록
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        Timber.tag("DEBUG").d("✅ MainApplication 실행됨")
        KakaoSdk.init(this, BuildConfig.KAKAO_NATIVE_APP_KEY)
        createNotificationChannels()

    }

    // 알림 채널 생성. minSdk가 26이므로 분기처리 생략
    private fun createNotificationChannels() {
        val channel = NotificationChannel(
            "default_channel",
                "기본 알림",
            NotificationManager.IMPORTANCE_DEFAULT
        )

        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)

    }
}