package com.linku

import android.app.NotificationManager
import android.app.PendingIntent
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.linku.core.domain.coroutine.ApplicationScope
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.preference.NotificationPreference
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber


@AndroidEntryPoint
class LinkUFireBaseMessageService : FirebaseMessagingService() {

    // FirebaseMessagingService는 생성자 주입이 불가. 따라서 필드 주입 사용
    @Inject
    lateinit var alarmRepository: AlarmRepository
    @Inject
    lateinit var notificationPreference: NotificationPreference

    @Inject
    @ApplicationScope
    lateinit var externalScope: CoroutineScope

    //FireBase에서 새 토큰이 발급되었을 때 호출되는 콜백
    override fun onNewToken(token: String) {
        super.onNewToken(token)

        externalScope.launch {
            // 화면 없이 실행되어 알릴 곳이 없으므로 실패를 버림
            alarmRepository.registerFCMToken(token)
        }
    }

    // FireBase로부터 메세지를 받았을 때 호출되는 콜백
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        externalScope.launch {

            // 푸시알림 활성화 안되어있으면 종료
            if (!notificationPreference.isMasterNotificationEnabled()) {
                Timber.tag("FCM").e("master notification off")
                return@launch
            }

            try {
                val title = message.notification?.title ?: "링큐"

                val body = requireNotNull(message.notification?.body) {
                    "알림 body가 없습니다."
                }

                val type = requireNotNull(message.data["type"]) {
                    "알림 데이터에 type이 없습니다."
                }

                val targetId = requireNotNull(message.data["targetId"]) {
                    "알림 데이터에 targetId가 없습니다."
                }

                val alarmId = requireNotNull(message.data["alarmId"]) {
                    "알림 데이터에 alarmId가 없습니다."
                }

                // 제목과 본문에는 닉네임이 들어갈 수 있어 ID만 기록
                Timber.tag("FCM").d("FCM 수신 alarmId: $alarmId, targetId: $targetId")

                // requestCode가 동일하면 FLAG_UPDATE_CURRENT가 기존 PendingIntent의 extras를
                // 덮어써서, 먼저 쌓인 알림이 마지막 알림의 목적지로 이동하는 버그가 발생함.
                val notificationId = alarmId.toInt()

                // 포그라운드에서 알림을 탭했을 때 앱의 진입 액티비티를 실행하며 알림 데이터를 전달
                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                    ?.apply {
                        putExtra("type", type)
                        putExtra("targetId", targetId)
                        putExtra("alarmId", alarmId)
                    }

                val pendingIntent = PendingIntent.getActivity(
                    this@LinkUFireBaseMessageService,
                    notificationId,
                    launchIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                ) ?: return@launch

                // 알림 제작
                val notification = NotificationCompat.Builder(this@LinkUFireBaseMessageService, CHANNEL_ID)
                    .setSmallIcon(R.drawable.img_noti_ex_2) // 상태바 표시 아이콘
                    .setLargeIcon( // 알림 확장 영역 표시용 앱 로고
                        BitmapFactory.decodeResource(
                            resources,
                            R.drawable.ic_logo
                        )
                    )
                    .setContentTitle(title)
                    .setContentText(body)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                // 알림 출력
                getSystemService(NotificationManager::class.java)
                    .notify(notificationId, notification)

            } catch (e: IllegalArgumentException) {
                Timber.tag("FCM").e(e, "FCM 메시지 처리 실패")
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "default_channel"
    }
}
