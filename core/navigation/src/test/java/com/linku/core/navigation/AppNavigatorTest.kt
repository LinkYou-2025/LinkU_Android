package com.linku.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.navigation.key.AccountSettingKey
import com.linku.core.navigation.key.AlarmListKey
import com.linku.core.navigation.key.CurationDetailKey
import com.linku.core.navigation.key.CurationHistoryKey
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.EmailLoginKey
import com.linku.core.navigation.key.EmailVerificationKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.NoticeKey
import com.linku.core.navigation.key.SaveLinkKey
import com.linku.core.navigation.key.SignUpPasswordKey
import com.linku.core.navigation.key.SocialTermsKey
import com.linku.core.navigation.key.SplashKey
import com.linku.core.navigation.key.TabKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 이동마다 어떤 화면을 남기고 닫는지 확인하는 테스트입니다. */
class AppNavigatorTest {

    private val tabStacks = listOf(HomeKey, FileKey, CurationKey, MyPageKey)
        .associateWith { NavBackStack<NavKey>() }
    private val state = NavigationState(
        currentTab = mutableStateOf(HomeKey),
        tabStacks = tabStacks,
        entryStack = NavBackStack(SplashKey),
    )
    private val navigator = AppNavigator(state)

    // ===== navigate =====

    @Test
    fun `화면을 열면 현재 탭에만 쌓인다`() {
        navigator.enterMain()
        navigator.selectTab(CurationKey)

        navigator.navigate(DETAIL)

        assertStack(CurationKey, CurationKey, DETAIL)
        assertStack(HomeKey, HomeKey)
        assertEquals(DETAIL, state.currentKey)
    }

    @Test
    fun `맨 위에 있는 화면을 다시 열면 무시한다`() {
        navigator.enterMain()

        navigator.navigate(LINK)
        navigator.navigate(LinkDetailKey(LINK.userLinkuId))

        assertStack(HomeKey, HomeKey, LINK)
    }

    @Test
    fun `인자가 다르면 같은 종류의 화면도 쌓는다`() {
        navigator.enterMain()

        navigator.navigate(LINK)
        navigator.navigate(OTHER_LINK)

        assertStack(HomeKey, HomeKey, LINK, OTHER_LINK)
    }

    @Test
    fun `로그인하는 중에 연 화면은 진입 스택에 쌓인다`() {
        navigator.openLogin()

        navigator.navigate(EmailLoginKey)

        assertEntry(LoginKey, EmailLoginKey)
        assertTabsEmpty()
    }

    // ===== goBack =====

    @Test
    fun `하위 화면에서 뒤로 가면 바로 앞 화면이 보인다`() {
        navigator.enterMain()
        navigator.selectTab(CurationKey)
        navigator.navigate(DETAIL)
        navigator.navigate(LINK)

        assertTrue(navigator.goBack())
        assertEquals(DETAIL, state.currentKey)
        assertTrue(navigator.goBack())
        assertEquals(CurationKey, state.currentKey)
    }

    @Test
    fun `다른 탭의 첫 화면에서 뒤로 가면 홈의 첫 화면이 보인다`() {
        navigator.enterMain()
        navigator.navigate(AlarmListKey)
        navigator.selectTab(MyPageKey)

        assertTrue(navigator.goBack())

        assertEquals(HomeKey, state.currentKey)
        assertStack(HomeKey, HomeKey)
    }

    @Test
    fun `홈의 첫 화면에서는 돌아갈 곳이 없다`() {
        navigator.enterMain()

        assertFalse(navigator.goBack())
        assertEquals(HomeKey, state.currentKey)
    }

    @Test
    fun `로그인 첫 화면에서는 돌아갈 곳이 없다`() {
        navigator.openLogin()

        assertFalse(navigator.goBack())
        assertEntry(LoginKey)
    }

    @Test
    fun `로그인 하위 화면에서 뒤로 가면 바로 앞 단계가 보인다`() {
        navigator.openLogin()
        navigator.navigate(EmailLoginKey)

        assertTrue(navigator.goBack())
        assertEntry(LoginKey)
    }

    @Test
    fun `보던 화면을 덮은 초대에서 뒤로 가면 보던 화면이 보인다`() {
        navigator.enterMain()
        navigator.selectTab(CurationKey)
        navigator.navigate(DETAIL)
        navigator.openInvitation(TOKEN)

        assertTrue(navigator.goBack())

        assertEquals(DETAIL, state.currentKey)
    }

    @Test
    fun `초대 링크로 앱을 처음 열었으면 초대에서 돌아갈 곳이 없다`() {
        navigator.openInvitation(TOKEN)

        assertFalse(navigator.goBack())
        assertTrue(state.currentKey is InvitationKey)
    }

    // ===== goBackTo =====

    @Test
    fun `지정한 화면까지 한 번에 돌아간다`() {
        navigator.openLogin()
        listOf(EmailLoginKey, EmailVerificationKey, SignUpPasswordKey).forEach(navigator::navigate)

        navigator.goBackTo(LoginKey)

        assertEntry(LoginKey)
    }

    @Test
    fun `지정한 화면이 스택에 없으면 아무것도 닫지 않는다`() {
        navigator.enterMain()
        navigator.navigate(LINK)

        navigator.goBackTo(AccountSettingKey)

        assertStack(HomeKey, HomeKey, LINK)
    }

    // ===== selectTab =====

    @Test
    fun `탭을 옮기면 떠난 탭에서 보던 화면을 보존한다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)

        navigator.selectTab(CurationKey)
        assertEquals(CurationKey, state.currentKey)

        navigator.selectTab(FileKey)
        assertEquals(LINK, state.currentKey)
    }

    @Test
    fun `홈을 떠날 때는 첫 화면만 남긴다`() {
        navigator.enterMain()
        navigator.navigate(AlarmListKey)
        navigator.navigate(LINK)

        navigator.selectTab(FileKey)

        assertStack(HomeKey, HomeKey)
    }

    @Test
    fun `선택된 탭을 다시 누르면 화면이 바뀌지 않는다`() {
        navigator.enterMain()
        navigator.navigate(LINK)

        navigator.selectTab(HomeKey)

        assertStack(HomeKey, HomeKey, LINK)
    }

    // ===== openFromNotification =====

    @Test
    fun `알림을 누르면 홈 위에 대상만 쌓고 다른 탭은 보존한다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)

        navigator.openFromNotification(NOTICE)

        assertEquals(NOTICE, state.currentKey)
        assertStack(HomeKey, HomeKey, NOTICE)
        assertStack(FileKey, FileKey, LINK)
    }

    @Test
    fun `알림을 연달아 누르면 앞서 연 대상을 닫는다`() {
        navigator.enterMain()
        navigator.navigate(AlarmListKey)

        navigator.openFromNotification(NOTICE)
        navigator.openFromNotification(LINK)

        assertStack(HomeKey, HomeKey, LINK)
    }

    @Test
    fun `초대를 처리하는 중에 알림을 누르면 알림의 대상이 보인다`() {
        navigator.enterMain()
        navigator.openInvitation(TOKEN)

        navigator.openFromNotification(NOTICE)

        assertEquals(NOTICE, state.currentKey)
        assertEntry()
    }

    // ===== openSaveLink, finishSaveLink =====

    @Test
    fun `저장 화면은 현재 탭에 쌓이고 탭은 바뀌지 않는다`() {
        navigator.enterMain()
        navigator.selectTab(CurationKey)

        navigator.openSaveLink()

        assertStack(CurationKey, CurationKey, SaveLinkKey())
        assertEquals(CurationKey, state.currentTab)
    }

    @Test
    fun `저장 화면이 이미 있으면 위의 화면을 닫고 URL만 바꾼다`() {
        navigator.enterMain()
        navigator.openSaveLink(URL)
        navigator.navigate(LINK)

        navigator.openSaveLink(OTHER_URL)

        assertStack(HomeKey, HomeKey, SaveLinkKey(OTHER_URL))
    }

    @Test
    fun `다른 탭에서 작성하던 저장 화면은 그대로 둔다`() {
        navigator.enterMain()
        navigator.selectTab(CurationKey)
        navigator.openSaveLink(URL)
        navigator.openFromNotification(NOTICE)

        navigator.openSaveLink(OTHER_URL)

        assertStack(CurationKey, CurationKey, SaveLinkKey(URL))
        assertStack(HomeKey, HomeKey, NOTICE, SaveLinkKey(OTHER_URL))
    }

    @Test
    fun `저장을 마치면 홈 위에 상세를 열고 원래 탭에서 저장 화면만 뺀다`() {
        navigator.enterMain()
        navigator.selectTab(CurationKey)
        navigator.navigate(DETAIL)
        navigator.openSaveLink(URL)

        navigator.finishSaveLink(LINK.userLinkuId)

        assertStack(HomeKey, HomeKey, LINK)
        assertEquals(LINK, state.currentKey)
        assertStack(CurationKey, CurationKey, DETAIL)
    }

    @Test
    fun `홈에서 저장을 마치면 홈이 한 번만 쌓인다`() {
        navigator.enterMain()
        navigator.navigate(AlarmListKey)
        navigator.openSaveLink(URL)

        navigator.finishSaveLink(LINK.userLinkuId)

        assertStack(HomeKey, HomeKey, LINK)
    }

    // ===== returnHome =====

    @Test
    fun `홈으로 가면 현재 탭과 홈만 첫 화면으로 되돌린다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)
        navigator.selectTab(CurationKey)
        navigator.navigate(CurationHistoryKey(2026))
        navigator.navigate(DETAIL)

        navigator.returnHome()

        assertEquals(HomeKey, state.currentKey)
        assertStack(CurationKey, CurationKey)
        assertStack(FileKey, FileKey, LINK)
        assertFalse(navigator.goBack())
    }

    @Test
    fun `알림으로 연 화면에서 홈으로 가면 홈의 첫 화면이 보인다`() {
        navigator.enterMain()
        navigator.openFromNotification(DETAIL)

        navigator.returnHome()

        assertStack(HomeKey, HomeKey)
    }

    @Test
    fun `앱을 처음 연 초대에 실패하면 탭을 채우고 홈을 연다`() {
        navigator.openInvitation(TOKEN)

        navigator.returnHome()

        assertEquals(HomeKey, state.currentKey)
        assertEntry()
        tabStacks.forEach { (tab, stack) -> assertEquals(listOf(tab), stack.toList()) }
    }

    // ===== openInvitation, acceptInvitation =====

    @Test
    fun `시작 화면에서 초대를 열면 시작 화면을 대신한다`() {
        navigator.openInvitation(TOKEN)

        assertEquals(listOf(TOKEN), state.entryStack.map { (it as InvitationKey).token })
    }

    @Test
    fun `초대를 다시 열면 같은 토큰이어도 새 초대로 바꾼다`() {
        navigator.enterMain()
        navigator.openInvitation(TOKEN)
        val first = state.currentKey

        navigator.openInvitation(TOKEN)

        assertEquals(1, state.entryStack.size)
        assertNotEquals(first, state.currentKey)
    }

    @Test
    fun `가입하는 중에 초대를 열면 보던 단계 위에 하나만 쌓인다`() {
        navigator.openLogin()
        navigator.navigate(EmailLoginKey)

        navigator.openInvitation(TOKEN)
        val invitation = InvitationKey(TOKEN)
        navigator.openInvitation(invitation)

        assertEntry(LoginKey, EmailLoginKey, invitation)
    }

    @Test
    fun `초대를 수락하면 홈과 파일만 첫 화면으로 되돌리고 파일을 연다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)
        navigator.selectTab(CurationKey)
        navigator.navigate(DETAIL)
        navigator.openInvitation(TOKEN)

        navigator.acceptInvitation()

        assertEquals(FileKey, state.currentKey)
        assertStack(FileKey, FileKey)
        assertStack(HomeKey, HomeKey)
        assertStack(CurationKey, CurationKey, DETAIL)
        assertEntry()
    }

    @Test
    fun `앱을 처음 연 초대를 수락하면 홈 위에 파일이 보인다`() {
        navigator.openInvitation(TOKEN)

        navigator.acceptInvitation()

        assertEquals(FileKey, state.currentKey)
        assertTrue(navigator.goBack())
        assertEquals(HomeKey, state.currentKey)
    }

    // ===== enterMain, openLogin, endSession =====

    @Test
    fun `로그인을 마치면 진입 화면을 비우고 탭을 채운다`() {
        navigator.openLogin()
        navigator.navigate(EmailLoginKey)
        assertFalse(state.hasTabs)

        navigator.enterMain()

        assertEquals(HomeKey, state.currentKey)
        assertEntry()
        assertTrue(state.hasTabs)
        assertFalse(navigator.goBack())
    }

    @Test
    fun `로그인 흐름이 없으면 탭을 비우고 로그인 첫 화면을 연다`() {
        navigator.enterMain()
        navigator.openInvitation(TOKEN)

        navigator.openLogin()

        assertEntry(LoginKey)
        assertTabsEmpty()
    }

    @Test
    fun `가입하는 중이면 초대만 닫고 보던 단계를 유지한다`() {
        navigator.openLogin()
        navigator.navigate(EmailLoginKey)
        navigator.navigate(SignUpPasswordKey)
        navigator.openInvitation(TOKEN)

        navigator.openLogin()

        assertEntry(LoginKey, EmailLoginKey, SignUpPasswordKey)
    }

    @Test
    fun `세션이 끝나면 모든 탭을 비우고 로그인 첫 화면만 남긴다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)
        navigator.selectTab(CurationKey)
        navigator.navigate(DETAIL)

        navigator.endSession()

        assertEntry(LoginKey)
        assertTabsEmpty()
        assertFalse(navigator.goBack())
    }

    @Test
    fun `세션이 끝난 뒤 다시 로그인하면 모든 탭이 첫 화면부터 보인다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)
        navigator.endSession()

        navigator.enterMain()

        assertEquals(HomeKey, state.currentKey)
        tabStacks.forEach { (tab, stack) -> assertEquals(listOf(tab), stack.toList()) }
    }

    // ===== 뒤로 가기로 이어지는 순서 =====

    @Test
    fun `다른 탭을 보면 홈이 맨 아래에 놓인다`() {
        navigator.enterMain()
        navigator.selectTab(FileKey)
        navigator.navigate(LINK)
        navigator.openInvitation(InvitationKey(TOKEN, id = "1"))

        assertEquals(
            listOf(HomeKey, FileKey, LINK, InvitationKey(TOKEN, id = "1")),
            state.stacksInBackOrder.flatten(),
        )
    }

    @Test
    fun `홈을 보면 홈이 한 번만 놓인다`() {
        navigator.enterMain()

        assertEquals(listOf<NavKey>(HomeKey), state.stacksInBackOrder.flatten())
    }

    // ===== 키 =====

    @Test
    fun `토큰이 든 키를 문자열로 바꾸면 토큰이 보이지 않는다`() {
        assertFalse(InvitationKey(TOKEN).toString().contains(TOKEN))
        assertFalse(SocialTermsKey(TOKEN, LoginType.KAKAO).toString().contains(TOKEN))
    }

    /** 탭의 스택이 [keys]와 같은지 확인합니다. */
    private fun assertStack(tab: TabKey, vararg keys: NavKey) {
        assertEquals(keys.toList(), tabStacks.getValue(tab).toList())
    }

    /** 진입 스택이 [keys]와 같은지 확인합니다. */
    private fun assertEntry(vararg keys: NavKey) {
        assertEquals(keys.toList(), state.entryStack.toList())
    }

    private fun assertTabsEmpty() {
        assertTrue(tabStacks.values.all { it.isEmpty() })
    }

    private companion object {
        const val TOKEN = "secret-token"
        const val URL = "https://example.com/1"
        const val OTHER_URL = "https://example.com/2"
        val LINK = LinkDetailKey(1L)
        val OTHER_LINK = LinkDetailKey(2L)
        val NOTICE = NoticeKey(3L)
        val DETAIL = CurationDetailKey("2026-07", 4L)
    }
}
