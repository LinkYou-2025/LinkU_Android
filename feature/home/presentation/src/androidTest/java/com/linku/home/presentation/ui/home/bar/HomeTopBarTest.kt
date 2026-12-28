package com.linku.home.presentation.ui.home.bar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 홈 상단 바의 내용이 상태 바 높이만큼만 내려가는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class HomeTopBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun 알림_아이콘은_상태_바_높이와_상관없이_상태_바에서_11dp_아래에_있다() {
        var inset by mutableStateOf(38.dp)
        var alarmCount = 0
        compose.setContent {
            WithWindowInsets(statusBar = inset) {
                ThemeProvider {
                    HomeTopBar(
                        isNoticeExist = true,
                        userName = "링큐",
                        selectedEmotionId = null,
                        onEmotionChange = {},
                        selectedTaskId = null,
                        onTaskChange = {},
                        situations = emptyList(),
                        recommendEnabled = false,
                        onRecommendClick = {},
                        isCollapsed = true,
                        expandEnabled = true,
                        onExpandClick = {},
                        hasRequestedRecommend = false,
                        onAlarmClick = { alarmCount++ },
                        onSearchClick = {},
                    )
                }
            }
        }

        // 알림 아이콘은 이름이 없어, 상단 바에서 처음 나오는 누를 수 있는 요소로 찾음
        val alarm = compose.onAllNodes(hasClickAction()).onFirst()
        alarm.performClick()
        compose.runOnIdle { assertEquals(1, alarmCount) }

        listOf(24.dp, 38.dp, 52.dp).forEach {
            inset = it
            assertEquals((it + 11.dp).value, alarm.getUnclippedBoundsInRoot().top.value, 1f)
        }
    }
}

/**
 * 기기와 상관없이 정해 둔 인셋을 받는 창에 [content]를 그립니다.
 *
 * @param statusBar 상태 바의 높이
 * @param content 인셋을 받을 내용
 */
@Composable
private fun WithWindowInsets(
    statusBar: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val insets = with(LocalDensity.current) {
        WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar.roundToPx(), 0, 0))
            .build()
    }
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
