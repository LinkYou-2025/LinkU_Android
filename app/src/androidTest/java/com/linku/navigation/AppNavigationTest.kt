package com.linku.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.AccountSettingKey
import com.linku.core.navigation.key.AlarmListKey
import com.linku.core.navigation.key.CurationDetailKey
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.CurationRemindKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.NoticeKey
import com.linku.core.navigation.key.SaveLinkKey
import com.linku.core.navigation.key.SplashKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 빈 화면을 띄운 앱에서 탭, 알림, 초대, 링크 저장, 세션 종료의 이동과 뒤로 가기, 복원을 검증합니다. */
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester = StateRestorationTester(compose)
    private val screens = ScreenLog()
    private lateinit var appState: AppState

    @Before
    fun setUp() {
        restorationTester.setContent {
            appState = rememberAppState(SplashKey)
            BlankScreenHost(appState, screens)
        }
    }

    // ===== 탭 =====

    @Test
    fun 탭의_하위_화면에서_뒤로_가면_그_탭의_첫_화면을_거쳐_홈으로_간다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        move { navigate(CurationRemindKey) }

        assertBackStack(CurationRemindKey, CurationKey, HomeKey)
    }

    @Test
    fun 하위_화면을_연_채_떠난_탭에_돌아오면_보던_화면이_그대로_보인다() {
        move { enterMain() }
        move { selectTab(FileKey) }
        move { navigate(LinkDetailKey(1L)) }
        val detail = screens.current

        move { selectTab(MyPageKey) }
        assertEquals(MyPageKey, currentKey())
        move { selectTab(FileKey) }

        assertEquals(LinkDetailKey(1L), currentKey())
        assertSame(detail, screens.current)
        assertTrue(screens.cleared.none { it === detail })
    }

    @Test
    fun 같은_항목을_빠르게_두_번_눌러도_화면은_하나만_열린다() {
        move { enterMain() }

        move {
            navigate(LinkDetailKey(1L))
            navigate(LinkDetailKey(1L))
        }

        assertBackStack(LinkDetailKey(1L), HomeKey)
    }

    // ===== 알림 =====

    @Test
    fun 다른_탭에서_알림을_누르면_홈_위에_열리고_보던_탭은_남는다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        move { navigate(CurationRemindKey) }
        val curation = screens.current

        move { openNotificationTarget(AlarmType.LINK, 7L) }
        assertEquals(HomeKey, currentTab())
        assertBackStack(LinkDetailKey(7L), HomeKey)

        move { selectTab(CurationKey) }
        assertSame(curation, screens.current)
    }

    @Test
    fun 홈의_하위_화면에서_알림을_연달아_누르면_마지막_알림만_홈_위에_남는다() {
        move { enterMain() }
        move { navigate(AlarmListKey) }

        move { openNotificationTarget(AlarmType.LINK, 7L) }
        move { openNotificationTarget(AlarmType.NOTICE, 8L) }

        assertBackStack(NoticeKey(8L), HomeKey)
    }

    // ===== 초대 =====

    @Test
    fun 초대를_처리하는_중에_뒤로_가면_보던_화면으로_돌아간다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        move { navigate(CurationRemindKey) }
        val curation = screens.current

        move { openInvitation(TOKEN) }
        assertTrue(currentKey() is InvitationKey)

        pressBack()
        assertEquals(CurationRemindKey, currentKey())
        assertSame(curation, screens.current)
    }

    @Test
    fun 초대로_앱을_시작해_연_파일_화면에서_뒤로_가면_홈이_보인다() {
        move { openInvitation(TOKEN) }

        move { acceptInvitation() }

        assertBackStack(FileKey, HomeKey)
    }

    @Test
    fun 초대를_수락하면_파일의_하위_화면만_닫히고_다른_탭은_그대로_남는다() {
        move { enterMain() }
        move { selectTab(FileKey) }
        move { navigate(LinkDetailKey(1L)) }
        move { selectTab(CurationKey) }
        move { navigate(CurationRemindKey) }
        val curation = screens.current
        move { openInvitation(TOKEN) }

        move { acceptInvitation() }
        val file = screens.current
        assertEquals(FileKey, currentKey())

        move { selectTab(CurationKey) }
        assertEquals(CurationRemindKey, currentKey())
        assertSame(curation, screens.current)

        move { selectTab(FileKey) }
        assertSame(file, screens.current)
        assertBackStack(FileKey, HomeKey)
    }

    @Test
    fun 같은_초대_링크를_다시_열면_처음부터_다시_처리한다() {
        move { enterMain() }
        move { openInvitation(TOKEN) }
        val first = screens.current

        move { openInvitation(TOKEN) }

        assertNotSame(first, screens.current)
        assertTrue(first in screens.cleared)
        pressBack()
        assertEquals(HomeKey, currentKey())
    }

    // ===== 작업을 마친 뒤의 이동 =====

    @Test
    fun 저장_화면이_열린_채_새_URL을_받으면_화면은_하나로_유지되고_URL만_바뀐다() {
        move { enterMain() }
        move { openSaveLink("https://example.com/first") }
        val saveLink = screens.current

        move { openSaveLink(URL_WITH_ESCAPES) }

        assertSame(saveLink, screens.current)
        assertBackStack(SaveLinkKey(URL_WITH_ESCAPES), HomeKey)
    }

    @Test
    fun URL_없이_열면_빈_저장_화면이_열린다() {
        move { enterMain() }

        move { openSaveLink() }

        assertEquals(SaveLinkKey(url = ""), currentKey())
    }

    @Test
    fun 다른_탭에서_저장하면_상세가_홈_위에_열리고_원래_탭은_저장하기_전_화면으로_남는다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        move { navigate(CurationRemindKey) }
        val curation = screens.current
        move { openSaveLink() }
        val saveLink = screens.current

        move { finishSaveLink(9L) }
        assertEquals(HomeKey, currentTab())
        assertBackStack(LinkDetailKey(9L), HomeKey)
        assertTrue(saveLink in screens.cleared)

        move { selectTab(CurationKey) }
        assertEquals(CurationRemindKey, currentKey())
        assertSame(curation, screens.current)
    }

    @Test
    fun 큐레이션_상세에서_홈으로_가면_큐레이션은_첫_화면으로_돌아가고_더_돌아갈_화면이_없다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        move { navigate(CurationDetailKey(month = "2026-12", curationId = 1L)) }

        move { returnHome() }

        assertBackStack(HomeKey)
        move { selectTab(CurationKey) }
        assertEquals(CurationKey, currentKey())
    }

    // ===== 세션 종료 =====

    @Test
    fun 세션이_끝난_뒤_다시_로그인해_탭을_열면_이전_사용자의_화면이_복원되지_않는다() {
        move { enterMain() }
        val previousScreens = TABS_ABOVE_HOME.map { tab ->
            move { selectTab(tab) }
            move { navigate(LinkDetailKey(1L)) }
            screens.current
        }

        move { endSession() }
        assertEquals(LoginKey, currentKey())
        assertTrue(screens.cleared.containsAll(previousScreens))

        move { enterMain() }
        TABS_ABOVE_HOME.forEach { tab ->
            move { selectTab(tab) }
            assertEquals(tab, currentKey())
            assertTrue(screens.current !in previousScreens)
        }
    }

    @Test
    fun 탭_위에_상세_화면을_쌓은_채_세션이_끝나도_로그인_화면만_남는다() {
        move { enterMain() }
        move { selectTab(FileKey) }
        move { navigate(LinkDetailKey(7L)) }

        move { endSession() }

        assertBackStack(LoginKey)
    }

    @Test
    fun 로그인_화면에서_세션이_끝나면_화면을_다시_만들지_않는다() {
        move { openLogin() }
        val login = screens.current

        move { endSession() }

        assertSame(login, screens.current)
        assertBackStack(LoginKey)
    }

    // ===== 복원 =====

    @Test
    fun 종료되었다가_되살아나면_보던_탭과_모든_탭의_화면이_복원된다() {
        move { enterMain() }
        move { navigate(LinkDetailKey(1L)) }
        move { openSaveLink(URL_WITH_ESCAPES) }
        move { selectTab(FileKey) }
        move { navigate(LinkDetailKey(2L)) }
        move { selectTab(MyPageKey) }
        move { navigate(AccountSettingKey) }

        restorationTester.emulateSavedInstanceStateRestore()

        assertEquals(MyPageKey, currentTab())
        assertEquals(AccountSettingKey, currentKey())
        move { selectTab(FileKey) }
        assertBackStack(LinkDetailKey(2L), FileKey, HomeKey)
    }

    @Test
    fun 초대를_처리한_뒤에_되살아나면_초대_화면이_다시_열리지_않는다() {
        move { openInvitation(TOKEN) }
        move { acceptInvitation() }

        restorationTester.emulateSavedInstanceStateRestore()

        assertBackStack(FileKey, HomeKey)
    }

    // ===== 이동과 확인 =====

    private fun move(action: AppNavigator.() -> Unit) {
        compose.runOnIdle { appState.navigator.action() }
        compose.waitForIdle()
    }

    private fun pressBack() {
        Espresso.pressBack()
        compose.waitForIdle()
    }

    private fun currentKey(): NavKey = compose.runOnIdle { appState.navigation.currentKey }

    private fun currentTab(): NavKey = compose.runOnIdle { appState.navigation.currentTab }

    /**
     * 뒤로 가기를 누를 때마다 [keys]의 화면이 차례로 보이고, 마지막 화면에서는 앱을 나가는지 확인합니다.
     *
     * @param keys 지금 보이는 화면부터 순서대로 보일 화면
     */
    private fun assertBackStack(vararg keys: NavKey) {
        keys.forEachIndexed { index, key ->
            if (index > 0) pressBack()
            assertEquals("뒤로 가기 ${index}번", key, currentKey())
        }
        // 되돌아갈 화면이 없으면 뒤로 가기를 가로채지 않고 시스템에 맡겨 앱을 나감
        assertFalse(compose.runOnIdle { compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() })
    }

    private companion object {
        const val TOKEN = "invitation-token"

        /** 주소에서 구분자로 쓰이는 문자와 이미 인코딩된 문자가 든 URL */
        const val URL_WITH_ESCAPES = "https://example.com/a%20b?q=한글&next=https%3A%2F%2Fa.b%2Fc#top"

        val TABS_ABOVE_HOME = listOf(CurationKey, FileKey, MyPageKey)
    }
}
