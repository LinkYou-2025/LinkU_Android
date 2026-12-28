package com.linku.mypage.presentation.screen

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.modifier.skeleton
import com.linku.core.designsystem.theme.LocalColorTheme
import com.linku.core.designsystem.preset.SettingsCardShape
import com.linku.core.designsystem.preset.settingsCardShadow
import com.linku.core.designsystem.theme.LocalFontTheme
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.alarm.AlarmAllowDialog
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.mypage.presentation.NotificationEvent
import com.linku.mypage.presentation.NotificationState
import com.linku.mypage.presentation.SharedNotificationViewModel
import com.linku.mypage.presentation.component.notification.NotificationSwitch
import com.linku.mypage.presentation.component.notification.SubNotificationSwitch
import com.linku.mypage.presentation.component.notification.SystemAlarmTab
import com.linku.mypage.presentation.action.ConfirmFirstPushPermission
import com.linku.mypage.presentation.action.NotificationAction
import com.linku.mypage.presentation.action.RefreshSystemAlarm
import com.linku.mypage.presentation.action.ToggleAll
import com.linku.mypage.presentation.action.ToggleCuration
import com.linku.mypage.presentation.action.ToggleFolder
import com.linku.mypage.presentation.action.ToggleLink
import com.linku.mypage.presentation.action.ToggleNotice
import com.linku.mypage.presentation.util.OnResumeEffect

@Composable
internal fun AlarmSettingScreen(
    onBackClick: () -> Unit,
    viewModel: SharedNotificationViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showPushAlarmDialog by remember { mutableStateOf(false) }

    // 이벤트 수신
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is NotificationEvent.ShowToast ->
                Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()
            is NotificationEvent.ShowPushAlarmDialog ->
                showPushAlarmDialog = true
        }
    }

    if (showPushAlarmDialog) {
        AlarmAllowDialog(
            onDismissRequest = { showPushAlarmDialog = false },
            onConfirmation = {
                showPushAlarmDialog = false
                viewModel.onAction(ConfirmFirstPushPermission)
            }
        )
    }

    // 액티비티가 ON_RESUME될 때마다
    // 시스템 알림 설정 상태를 최신 값으로 갱신
    // 사용자가 시스템 알람 화면에서 알람 설정을 바꾸고 앱으로 돌아오는 상황에 대응
    OnResumeEffect {
        viewModel.onAction(RefreshSystemAlarm)
    }

    AlarmSettingScreenContent(
        state = state,
        onBackClick = onBackClick,
        onAction = viewModel::onAction
    )
}

@Composable
private fun AlarmSettingScreenContent(
    state: NotificationState,
    onBackClick: () -> Unit,
    onAction: (NotificationAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalColorTheme.current.gray[100])
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 21.dp, start = 20.dp, end = 20.dp)
                .height(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_back_app_curation_design_file_link_login_mypage_navigation),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(11.dp)
                    .noRippleClickable { onBackClick() }
            )

            Text(
                text = "알림 설정",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = LocalFontTheme.current.font,
                color = LocalColorTheme.current.black,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(40.75.dp))

        val context = LocalContext.current
        SystemAlarmTab(
            onClick = {
                // 기기 알람 설정 화면으로 이동
                val intent = Intent(
                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                ).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(intent)
            },
            isSystemAlarmAllowed = state.isSystemAlarmAllowed,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 알림 수신 설정 토글
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .settingsCardShadow()
                .clip(SettingsCardShape)
                .background(LocalColorTheme.current.white)
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .skeleton(isLoading = state.isLoading)
        ) {
            NotificationSwitch(
                title = "모든 푸시 알림",
                checked = state.alarmToggleUiState.isAllEnabled,
                onCheckedChange = { onAction(ToggleAll(it)) }
            )

            if (state.alarmToggleUiState.isAllEnabled) {
                Spacer(modifier = Modifier.height(15.dp))

                SubNotificationSwitch(
                    title = "링크 활동 알림",
                    checked = state.alarmToggleUiState.isLinkEnabled,
                    onCheckedChange = { onAction(ToggleLink(it)) }
                )

                Spacer(modifier = Modifier.height(15.dp))

                SubNotificationSwitch(
                    title = "폴더 공유 및 권한 알림",
                    checked = state.alarmToggleUiState.isFolderEnabled,
                    onCheckedChange = { onAction(ToggleFolder(it)) }
                )

                Spacer(modifier = Modifier.height(15.dp))

                SubNotificationSwitch(
                    title = "AI 큐레이션 알림",
                    checked = state.alarmToggleUiState.isCurationEnabled,
                    onCheckedChange = { onAction(ToggleCuration(it)) }
                )

                Spacer(modifier = Modifier.height(15.dp))

                SubNotificationSwitch(
                    title = "공지 및 서비스 알림",
                    checked = state.alarmToggleUiState.isNoticeEnabled,
                    onCheckedChange = { onAction(ToggleNotice(it)) }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlarmSettingScreenPreview() {
    ThemeProvider {
        AlarmSettingScreenContent(
            state = NotificationState(
                isSystemAlarmAllowed = true,
                alarmToggleUiState = AlarmSetting(
                    isAllEnabled = true,
                    isLinkEnabled = true,
                    isFolderEnabled = true,
                    isCurationEnabled = true,
                    isNoticeEnabled = true
                )
            ),
            onBackClick = {},
            onAction = {}
        )
    }
}
