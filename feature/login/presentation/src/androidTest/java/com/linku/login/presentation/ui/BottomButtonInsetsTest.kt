package com.linku.login.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.util.scaler
import com.linku.core.domain.model.auth.Purpose
import com.linku.login.presentation.ui.layout.SignUpSelectionLayout
import com.linku.login.presentation.ui.layout.SignUpStepLayout
import com.linku.login.presentation.ui.terms.ServiceTermsScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 하단 버튼이 시스템 내비게이션 바와 키보드 중 높은 쪽 위에 인셋을 한 번만 더해 놓이는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class BottomButtonInsetsTest {
    @get:Rule
    val compose = createComposeRule()

    /** 키보드가 없을 때 `BottomGradientButton`이 두는 여백. 창 높이의 16/917 */
    private var buttonMargin = 0.dp

    /** 선택 화면이 버튼 아래에 더 두는 여백 */
    private var selectionMargin = 0.dp

    @Test
    fun 회원가입_단계_화면의_버튼은_인셋_위에_놓인다() {
        setContent {
            SignUpStepLayout(
                currentStep = 2,
                title = "제목",
                buttonText = BUTTON,
                buttonEnabled = true,
                onNextClick = {},
            ) {}
        }

        assertButtonGap(BUTTON) { keyboardShown -> if (keyboardShown) 20.dp else buttonMargin }
    }

    @Test
    fun 회원가입_선택_화면의_버튼은_인셋_위에_놓인다() {
        setContent {
            SignUpSelectionLayout(
                currentStep = 3,
                titleText = AnnotatedString("제목"),
                subText = "설명",
                items = Purpose.entries.toList(),
                selectedItems = emptyList(),
                iconPainter = { it.iconPainter },
                buttonText = BUTTON,
                canProceed = true,
                onButtonClick = {},
                onToggle = {},
            )
        }

        assertButtonGap(BUTTON) { keyboardShown ->
            selectionMargin + if (keyboardShown) 20.dp else buttonMargin
        }
    }

    @Test
    fun 약관_화면의_버튼은_인셋_바로_위에_놓인다() {
        setContent {
            ServiceTermsScreen(onAgreeClicked = {}, onBackClicked = {})
        }

        assertButtonGap("약관에 동의합니다") { 0.dp }
    }

    private var navigationBar by mutableStateOf(0.dp)
    private var keyboard by mutableStateOf(0.dp)

    private fun setContent(content: @Composable () -> Unit) {
        compose.setContent {
            WithWindowInsets(navigationBar = navigationBar, keyboard = keyboard) {
                ThemeProvider {
                    // 화면의 여백이 창 크기에 비례하므로 같은 창에서 계산한 값을 기준으로 씀
                    val windowHeight = with(LocalDensity.current) {
                        LocalWindowInfo.current.containerSize.height.toDp()
                    }
                    val extra = 16.scaler
                    SideEffect {
                        buttonMargin = windowHeight * (16f / 917f)
                        selectionMargin = extra
                    }
                    Box(Modifier.fillMaxSize().testTag(SCREEN)) { content() }
                }
            }
        }
    }

    /**
     * 인셋을 바꿔 가며 화면 아래에서 버튼까지의 거리를 확인합니다.
     *
     * @param text 버튼의 글자
     * @param margin 인셋 위에 화면이 두는 여백. 키보드가 보이면 `true`를 받음
     */
    private fun assertButtonGap(text: String, margin: (keyboardShown: Boolean) -> Dp) {
        listOf(0.dp to 0.dp, 24.dp to 0.dp, 48.dp to 0.dp, 48.dp to 300.dp).forEach { (bar, ime) ->
            navigationBar = bar
            keyboard = ime
            val screen = compose.onNodeWithTag(SCREEN).getUnclippedBoundsInRoot()
            val button = compose.onNodeWithText(text).getUnclippedBoundsInRoot()
            assertEquals(
                "내비게이션 바 $bar, 키보드 $ime",
                (maxOf(bar, ime) + margin(ime > 0.dp)).value,
                (screen.bottom - button.bottom).value,
                1f,
            )
        }
    }

    private companion object {
        const val SCREEN = "screen"
        const val BUTTON = "다음"
    }
}

/**
 * 기기와 상관없이 정해 둔 인셋을 받는 창에 [content]를 그립니다.
 *
 * @param navigationBar 시스템 내비게이션 바의 높이
 * @param keyboard 키보드의 높이
 * @param content 인셋을 받을 내용
 */
@Composable
private fun WithWindowInsets(
    navigationBar: Dp = 0.dp,
    keyboard: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val insets = with(LocalDensity.current) {
        WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar.roundToPx()))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard.roundToPx()))
            .build()
    }
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
