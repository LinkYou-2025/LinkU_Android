package com.linku.navigation

import androidx.activity.ComponentActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavGraph
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.navigation.LinkuRoute
import com.linku.file.presentation.deeplink.InvitationRoute
import com.linku.link.presentation.navigation.LinkRoute
import com.linku.link.presentation.navigation.saveLinkArguments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 빈 화면을 등록한 앱의 그래프에서 세션 종료, 초대, 링크 저장 화면의 이동과 백스택을 검증합니다. */
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: TestNavHostController
    private lateinit var appState: AppState

    @Before
    fun setUp() {
        compose.runOnUiThread {
            navigator = TestNavHostController(compose.activity).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
        }
        compose.setContent {
            appState = rememberAppState(navigator)
            NavHost(
                navController = navigator,
                startDestination = AppRoute.SPLASH,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
            ) {
                composable(AppRoute.SPLASH) {}
                composable(LinkuRoute.LOGIN) {}
                composable(LinkuRoute.HOME) {}
                TABS_ABOVE_HOME.forEach { tab -> composable(tab.route) {} }
                composable(LinkRoute.LINK_DETAIL_PATTERN) {}
                composable(LinkRoute.SAVE_LINK_PATTERN, arguments = saveLinkArguments()) {}
                composable(InvitationRoute.PATTERN) {}
            }
        }
    }

    // ===== 세션 종료 =====

    @Test
    fun 세션이_끝난_뒤_다시_로그인해_탭을_열면_이전_사용자의_화면이_복원되지_않는다() {
        openHomeFrom(AppRoute.SPLASH)
        val previousEntries = TABS_ABOVE_HOME.associateWith { tab ->
            openTab(tab)
            keepViewModel()
            entryId()
        }

        // 세션이 이어지는 동안에는 보던 화면이 복원되어야 아래의 비교가 의미 있음
        TABS_ABOVE_HOME.forEach { tab ->
            openTab(tab)
            assertEquals(previousEntries[tab], entryId())
        }

        navigate { openLoginAfterSessionEnd(it) }
        openHomeFrom(LinkuRoute.LOGIN)

        TABS_ABOVE_HOME.forEach { tab ->
            openTab(tab)
            assertNotEquals(tab.name, previousEntries[tab], entryId())
        }
        assertEquals(TABS_ABOVE_HOME.size, clearedViewModels)
    }

    @Test
    fun 탭_위에_상세_화면을_쌓은_채_세션이_끝나도_로그인_화면만_남는다() {
        openHomeFrom(AppRoute.SPLASH)
        openTab(LinkuNavigationItem.FILE)
        navigate { it.navigate(LinkRoute.linkDetail(7L)) }

        navigate { openLoginAfterSessionEnd(it) }

        assertEquals(listOf(LinkuRoute.LOGIN), routes())

        // 되돌아갈 화면이 없으면 뒤로 가기를 가로채지 않고 시스템에 맡겨 앱을 나감
        assertFalse(compose.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun 로그인_화면에서_세션이_끝나면_화면을_다시_열지_않는다() {
        navigate { openLogin(it) }
        val login = entryId()

        navigate { openLoginAfterSessionEnd(it) }

        assertEquals(login, entryId())
        assertEquals(listOf(LinkuRoute.LOGIN), routes())
    }

    // ===== 초대 =====

    @Test
    fun 초대로_앱을_시작해_연_파일_화면에서_뒤로_가면_홈이_보인다() {
        navigate {
            it.navigate(InvitationRoute.create(TOKEN)) {
                popUpTo(AppRoute.SPLASH) { inclusive = true }
            }
        }

        navigate { openFileFromInvitation(it) }
        assertEquals(listOf(LinkuRoute.HOME, LinkuRoute.FILE), routes())

        Espresso.pressBack()
        assertEquals(listOf(LinkuRoute.HOME), routes())
    }

    @Test
    fun 초대로_연_파일_화면은_이전에_보던_파일_화면을_복원하지_않고_탭_이동에서_유지된다() {
        openHomeFrom(AppRoute.SPLASH)
        openTab(LinkuNavigationItem.FILE)
        val previousFile = entryId()
        openTab(LinkuNavigationItem.CURATION)
        navigate { it.navigate(InvitationRoute.create(TOKEN)) }

        navigate { openFileFromInvitation(it) }
        val invitedFile = entryId()
        assertNotEquals(previousFile, invitedFile)
        assertEquals(listOf(LinkuRoute.HOME, LinkuRoute.FILE), routes())

        openTab(LinkuNavigationItem.MY_PAGE)
        openTab(LinkuNavigationItem.FILE)
        assertEquals(invitedFile, entryId())
        assertEquals(listOf(LinkuRoute.HOME, LinkuRoute.FILE), routes())
    }

    // ===== 링크 저장 화면 =====

    @Test
    fun 저장_화면이_열린_채_새_URL을_받으면_화면은_하나로_유지되고_인자만_바뀐다() {
        openHomeFrom(AppRoute.SPLASH)
        navigate { appState.navigateToSaveLinkWithUrl("https://example.com/first") }
        val saveLink = entryId()

        navigate { appState.navigateToSaveLinkWithUrl(URL_WITH_ESCAPES) }

        assertEquals(listOf(LinkuRoute.HOME, LinkRoute.SAVE_LINK_PATTERN), routes())
        assertEquals(saveLink, entryId())
        assertEquals(URL_WITH_ESCAPES, savedUrl())
    }

    @Test
    fun URL_없이_열면_빈_저장_화면이_열린다() {
        openHomeFrom(AppRoute.SPLASH)

        navigate { appState.requestSaveLink() }

        assertEquals(LinkRoute.SAVE_LINK_PATTERN, routes().last())
        assertTrue(savedUrl().isEmpty())
    }

    // ===== 이동과 확인 =====

    /** 사라진 [KeptViewModel]의 수 */
    private var clearedViewModels = 0

    /** 화면이 백스택과 보관된 탭에서 모두 사라졌는지 알아보려고 화면에 두는 ViewModel입니다. */
    class KeptViewModel : ViewModel() {
        var onClear: () -> Unit = {}
        override fun onCleared() = onClear()
    }

    private fun keepViewModel() = compose.runOnIdle {
        val entry = checkNotNull(navigator.currentBackStackEntry)
        ViewModelProvider(entry, ViewModelProvider.NewInstanceFactory())[KeptViewModel::class.java]
            .onClear = { clearedViewModels++ }
    }

    private fun navigate(move: (TestNavHostController) -> Unit) {
        compose.runOnIdle { move(navigator) }
        compose.waitForIdle()
    }

    /** 시작하거나 로그인한 뒤처럼 [route]를 지우고 홈을 엽니다. */
    private fun openHomeFrom(route: String) = navigate {
        it.navigate(LinkuRoute.HOME) { popUpTo(route) { inclusive = true } }
    }

    private fun openTab(tab: LinkuNavigationItem) = navigate { appState.navigateToTab(tab) }

    /** 현재 화면의 백스택 항목 ID. 복원한 화면은 이전과 같은 ID를 가짐 */
    private fun entryId(): String? = compose.runOnIdle { navigator.currentBackStackEntry?.id }

    /** 맨 아래부터 쌓인 화면의 경로 */
    private fun routes(): List<String?> = compose.runOnIdle {
        navigator.backStack.map { it.destination }.filter { it !is NavGraph }.map { it.route }
    }

    private fun savedUrl(): String = compose.runOnIdle {
        navigator.currentBackStackEntry?.arguments?.getString("url").orEmpty()
    }

    private companion object {
        const val TOKEN = "invitation-token"

        /** 경로에서 구분자로 쓰이는 문자와 이미 인코딩된 문자가 든 URL */
        const val URL_WITH_ESCAPES = "https://example.com/a%20b?q=한글&next=https%3A%2F%2Fa.b%2Fc#top"

        val TABS_ABOVE_HOME = listOf(
            LinkuNavigationItem.CURATION,
            LinkuNavigationItem.FILE,
            LinkuNavigationItem.MY_PAGE,
        )

        val LinkuNavigationItem.route: String
            get() = when (this) {
                LinkuNavigationItem.HOME -> LinkuRoute.HOME
                LinkuNavigationItem.FILE -> LinkuRoute.FILE
                LinkuNavigationItem.CURATION -> LinkuRoute.CURATION
                LinkuNavigationItem.MY_PAGE -> LinkuRoute.MY_PAGE
            }
    }
}
