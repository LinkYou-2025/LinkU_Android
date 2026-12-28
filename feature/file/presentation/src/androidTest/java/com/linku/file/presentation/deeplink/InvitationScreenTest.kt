package com.linku.file.presentation.deeplink

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.file.presentation.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 초대를 처리하는 동안 보이는 화면이 스크린 리더에 처리 중임을 알리는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class InvitationScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun 화면이_열리면_처리_중이라고_알리고_진행_표시에도_같은_설명을_붙인다() {
        compose.setContent { ThemeProvider { InvitationScreen() } }
        val description = compose.activity.getString(R.string.invitation_processing_description)

        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, description))
            .assertIsDisplayed()

        // 끝나는 때를 알 수 없으므로 진행률 없이 진행 중인 상태만 알림
        compose.onNodeWithContentDescription(description)
            .assertIsDisplayed()
            .assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
    }
}
