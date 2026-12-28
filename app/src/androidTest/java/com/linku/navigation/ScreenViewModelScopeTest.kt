package com.linku.navigation

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.AccountSettingKey
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.EmailLoginKey
import com.linku.core.navigation.key.EmailVerificationKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.InterestSelectionKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.PurposeSelectionKey
import com.linku.core.navigation.key.SignUpPasswordKey
import com.linku.core.navigation.key.SplashKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 화면마다 자기 ViewModel을 갖고, 부모를 지정한 화면만 부모의 ViewModel을 함께 쓰는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class ScreenViewModelScopeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val screens = ScreenLog()
    private lateinit var appState: AppState

    /** 화면을 다시 만든 뒤에도 같은 자리에 그려 저장한 상태를 찾도록 한 곳에 둔 내용 */
    private val content: @Composable () -> Unit = {
        appState = rememberAppState(SplashKey)
        BlankScreenHost(appState, screens)
    }

    @Before
    fun setUp() = compose.setContent(content)

    @Test
    fun 두_탭에서_연_같은_링크는_서로_다른_ViewModel을_쓴다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        move { navigate(LinkDetailKey(1L)) }
        val fromCuration = screens.current
        move { selectTab(FileKey) }
        move { navigate(LinkDetailKey(1L)) }
        val fromFile = screens.current
        assertNotSame(fromCuration, fromFile)

        // 한쪽을 닫아도 다른 탭의 상세는 남아 있어야 함
        move { goBack() }
        assertTrue(fromFile in screens.cleared && fromCuration !in screens.cleared)
        move { selectTab(CurationKey) }
        assertSame(fromCuration, screens.current)
    }

    @Test
    fun 가입_단계들은_이메일_로그인의_ViewModel을_함께_쓰고_이메일_로그인을_닫으면_정리된다() {
        move { openLogin() }
        move { navigate(EmailLoginKey) }
        val emailLogin = screens.current

        move { navigate(EmailVerificationKey) }
        assertSame(emailLogin, screens.parent)
        move { navigate(SignUpPasswordKey) }
        assertSame(emailLogin, screens.parent)

        // 앞 단계로 돌아가는 동안에는 남아 있다가 로그인 첫 화면으로 나가야 정리됨
        move { goBack() }
        assertTrue(emailLogin !in screens.cleared)
        move { goBackTo(LoginKey) }
        assertTrue(emailLogin in screens.cleared)

        move { navigate(EmailLoginKey) }
        assertNotSame(emailLogin, screens.current)
    }

    @Test
    fun 마이페이지의_하위_화면은_지정한_부모의_ViewModel만_함께_쓴다() {
        move { enterMain() }
        move { selectTab(MyPageKey) }
        val myPage = screens.current

        move { navigate(AccountSettingKey) }
        assertSame(myPage, screens.parent)

        move { navigate(PurposeSelectionKey) }
        val purpose = screens.current
        move { navigate(InterestSelectionKey) }
        assertSame(purpose, screens.parent)

        move { goBackTo(AccountSettingKey) }
        assertTrue(purpose in screens.cleared)
        assertTrue(myPage !in screens.cleared)
    }

    @Test
    fun 화면_설정이_바뀌어도_보던_화면과_ViewModel이_남는다() {
        move { enterMain() }
        move { selectTab(CurationKey) }
        val curation = screens.current
        move { selectTab(FileKey) }
        move { navigate(LinkDetailKey(1L)) }
        val detail = screens.current

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity -> activity.setContent(content = content) }
        compose.waitForIdle()

        assertEquals(LinkDetailKey(1L), compose.runOnIdle { appState.navigation.currentKey })
        assertSame(detail, screens.current)
        move { selectTab(CurationKey) }
        assertSame(curation, screens.current)
        assertTrue(detail !in screens.cleared && curation !in screens.cleared)
    }

    private fun move(action: AppNavigator.() -> Unit) {
        compose.runOnIdle { appState.navigator.action() }
        compose.waitForIdle()
    }
}
