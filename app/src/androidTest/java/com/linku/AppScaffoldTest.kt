package com.linku

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.preset.OverlayScrim
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.navigation.LinkuNavigationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 앱의 틀이 화면에 남기는 인셋, 하단 바까지 덮는 딤, 뒤로 가기의 처리 순서를 검증합니다. */
@RunWith(AndroidJUnit4::class)
class AppScaffoldTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun 하단_바가_있으면_본문에는_하단_바가_가리지_않은_인셋만_남는다() {
        var keyboard by mutableStateOf(0.dp)
        compose.setContent {
            WithWindowInsets(statusBar = 24.dp, navigationBar = 48.dp, keyboard = keyboard) {
                Shell(showNavigationBar = true) { SafeContent() }
            }
        }

        // 하단 바가 시스템 내비게이션 바까지 차지하므로 본문은 하단 바 바로 위에서 끝남
        assertSafeContent(top = 24f, bottom = 70f + 48f)

        // 키보드가 하단 바보다 높으면 하단 바의 높이를 더하지 않고 키보드 위에서 끝남
        keyboard = 300.dp
        assertSafeContent(top = 24f, bottom = 300f)
    }

    @Test
    fun 하단_바가_없으면_본문에_시스템_바_인셋이_그대로_남는다() {
        compose.setContent {
            WithWindowInsets(statusBar = 24.dp, navigationBar = 48.dp) {
                Shell(showNavigationBar = false) { SafeContent() }
            }
        }

        assertSafeContent(top = 24f, bottom = 48f)
    }

    @Test
    fun 딤은_본문과_하단_바와_시스템_내비게이션_바_뒤까지_덮는다() {
        var dimmed by mutableStateOf(false)
        compose.setContent {
            WithWindowInsets(navigationBar = 48.dp) {
                Shell(showNavigationBar = true, dimmed = dimmed) {}
            }
        }
        assertLeftEdgeColors(Color.White)

        dimmed = true
        assertLeftEdgeColors(OverlayScrim.compositeOver(Color.White))
    }

    @Test
    fun 본문에서_나중에_등록한_뒤로_가기가_화면_이동보다_먼저_처리된다() {
        var menuOpen by mutableStateOf(true)
        lateinit var navController: NavHostController
        compose.setContent {
            Shell(showNavigationBar = false) {
                navController = rememberNavController()
                NavHost(navController, startDestination = FIRST) {
                    composable(FIRST) { Text(FIRST) }
                    composable(SECOND) { Text(SECOND) }
                }
                BackHandler(enabled = menuOpen) { menuOpen = false }
            }
        }
        compose.runOnIdle { navController.navigate(SECOND) }
        compose.onNodeWithText(SECOND).assertIsDisplayed()

        pressBack()
        compose.onNodeWithText(SECOND).assertIsDisplayed()
        compose.runOnIdle { assertFalse(menuOpen) }

        pressBack()
        compose.onNodeWithText(FIRST).assertIsDisplayed()
    }

    private fun pressBack() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    /**
     * 인셋을 피한 본문이 틀의 위아래에서 떨어진 거리를 확인합니다.
     *
     * @param top 위에서 떨어진 거리(dp)
     * @param bottom 아래에서 떨어진 거리(dp)
     */
    private fun assertSafeContent(top: Float, bottom: Float) {
        val shell = compose.onNodeWithTag(SHELL).getUnclippedBoundsInRoot()
        val content = compose.onNodeWithTag(CONTENT).getUnclippedBoundsInRoot()
        assertEquals(top, (content.top - shell.top).value, 1f)
        assertEquals(bottom, (shell.bottom - content.bottom).value, 1f)
    }

    /** 내용이 없는 왼쪽 가장자리에서 본문, 하단 바, 시스템 내비게이션 바 자리의 색을 확인합니다. */
    private fun assertLeftEdgeColors(expected: Color) {
        val pixels = compose.onNodeWithTag(SHELL).captureToImage().toPixelMap()
        val density = compose.density.density
        val fromBottom = listOf(300, 48 + 35, 24)
        fromBottom.forEach { dp ->
            val actual = pixels[2, pixels.height - (dp * density).toInt()]
            assertEquals("아래에서 ${dp}dp", expected.red, actual.red, 0.02f)
            assertEquals("아래에서 ${dp}dp", expected.green, actual.green, 0.02f)
            assertEquals("아래에서 ${dp}dp", expected.blue, actual.blue, 0.02f)
        }
    }

    /**
     * 테스트마다 달라지는 값만 받는 앱의 틀입니다.
     *
     * @param showNavigationBar 하단 바 표시 여부
     * @param dimmed 화면과 하단 바를 함께 어둡게 덮을지 여부
     * @param content 틀 안에 그릴 화면
     */
    @Composable
    private fun Shell(
        showNavigationBar: Boolean,
        dimmed: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        ThemeProvider {
            Box(Modifier.testTag(SHELL)) {
                AppScaffold(
                    currentTab = LinkuNavigationItem.HOME,
                    showNavigationBar = showNavigationBar,
                    statusBarDarkIcons = true,
                    navigationBarDarkIcons = true,
                    dimmed = dimmed,
                    onTabClick = {},
                    onAddClick = {},
                    overlay = {},
                    content = content,
                )
            }
        }
    }

    /** 시스템 바와 키보드를 피한 영역을 채우는 본문입니다. */
    @Composable
    private fun SafeContent() {
        Box(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .testTag(CONTENT)
        )
    }

    private companion object {
        const val SHELL = "shell"
        const val CONTENT = "content"
        const val FIRST = "first"
        const val SECOND = "second"
    }
}

/**
 * 기기와 상관없이 정해 둔 인셋을 받는 창에 [content]를 그립니다.
 *
 * @param statusBar 상태 바의 높이
 * @param navigationBar 시스템 내비게이션 바의 높이
 * @param keyboard 키보드의 높이
 * @param content 인셋을 받을 내용
 */
@Composable
private fun WithWindowInsets(
    statusBar: Dp = 0.dp,
    navigationBar: Dp = 0.dp,
    keyboard: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val insets = with(LocalDensity.current) {
        WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar.roundToPx(), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar.roundToPx()))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard.roundToPx()))
            .build()
    }
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
