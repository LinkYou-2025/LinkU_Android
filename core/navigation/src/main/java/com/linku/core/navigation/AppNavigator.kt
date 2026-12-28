package com.linku.core.navigation

import androidx.compose.runtime.Stable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.SaveLinkKey
import com.linku.core.navigation.key.TabKey

/**
 * 앱의 화면 기록을 바꾸는 유일한 클래스입니다.
 *
 * 기능 모듈은 열 화면의 키만 넘기고, 어떤 화면을 남기고 닫을지는 여기서 정합니다. 알림과 초대처럼 보던 흐름에
 * 끼어든 이동은 떠난 탭을 그대로 두고, 저장 성공처럼 흐름을 끝낸 이동은 자기 화면을 정리합니다.
 *
 * @param state 이동할 때마다 바꿀 화면 기록
 */
@Stable
class AppNavigator(private val state: NavigationState) {

    private val home: NavBackStack<NavKey>
        get() = state.tabStacks.getValue(HomeKey)

    // ===== 화면 열고 닫기 =====

    /**
     * 보던 화면 위에 새 화면을 엽니다.
     *
     * @param key 열 화면. 이미 맨 위에 있는 화면이면 무시하므로 빠르게 두 번 눌러도 하나만 열림
     */
    fun navigate(key: NavKey) {
        if (state.currentKey == key) return
        state.visibleStack.add(key)
    }

    /**
     * 보던 화면을 닫습니다. 다른 탭의 첫 화면이면 홈으로 갑니다.
     *
     * @return 돌아갈 화면이 있으면 `true`. `false`면 앱을 나갈지 호출한 쪽이 정해야 함
     */
    fun goBack(): Boolean {
        if (state.isEntryVisible) {
            // 맨 아래 화면이면 덮고 있던 탭으로 돌아가고, 탭이 비어 있으면 돌아갈 곳이 없음
            if (state.entryStack.size == 1 && !state.hasTabs) return false
            state.entryStack.removeAt(state.entryStack.lastIndex)
            return true
        }

        return when {
            state.visibleStack.size > 1 -> {
                state.visibleStack.removeAt(state.visibleStack.lastIndex)
                true
            }

            state.currentTab != HomeKey -> {
                selectTab(HomeKey)
                true
            }

            else -> false
        }
    }

    /**
     * 지정한 화면이 보일 때까지 위의 화면을 닫습니다. 여러 단계로 이어진 흐름을 한 번에 끝낼 때 사용합니다.
     *
     * @param key 돌아갈 화면. 보던 스택에 없으면 아무것도 닫지 않음
     */
    fun goBackTo(key: NavKey) {
        val index = state.visibleStack.lastIndexOf(key)
        if (index >= 0) state.visibleStack.trimTo(index + 1)
    }

    // ===== 탭 =====

    /**
     * 탭을 엽니다. 떠난 탭에서 보던 화면은 그대로 두고, 홈만 첫 화면을 남깁니다.
     *
     * @param tab 열 탭
     */
    fun selectTab(tab: TabKey) {
        if (state.currentTab == tab) return

        // 다른 탭의 첫 화면에서 뒤로 가면 홈의 첫 화면이 보여야 함
        if (state.currentTab == HomeKey) home.trimTo(1)
        state.currentTab = tab
    }

    /**
     * 현재 탭과 홈을 첫 화면으로 되돌리고 홈을 엽니다. 하던 작업을 끝내고 홈으로 갈 때 사용합니다.
     */
    fun returnHome() {
        state.entryStack.clear()
        fillTabs()
        state.tabStacks.getValue(state.currentTab).trimTo(1)
        home.trimTo(1)
        state.currentTab = HomeKey
    }

    // ===== 알림 =====

    /**
     * 알림이 가리키는 화면을 홈 위에 엽니다. 홈에서 보던 하위 화면은 닫고 다른 탭의 화면은 그대로 둡니다.
     *
     * @param key 알림의 대상 화면
     */
    fun openFromNotification(key: NavKey) {
        // 처리 중인 초대가 덮고 있으면 알림의 대상이 보이지 않음
        state.entryStack.clear()
        fillTabs()
        home.replaceWith(HomeKey, key)
        state.currentTab = HomeKey
    }

    // ===== 링크 저장 =====

    /**
     * 링크 저장 화면을 엽니다.
     *
     * 현재 탭에 저장 화면이 있으면 위의 화면을 닫고 URL만 바꿉니다. 다른 탭에서 작성하던 저장 화면은 그대로
     * 둡니다.
     *
     * @param url 저장 폼에 채울 URL. 빈 폼을 열면 빈 문자열
     */
    fun openSaveLink(url: String = "") {
        val stack = state.visibleStack
        val index = stack.indexOfLast { it is SaveLinkKey }

        if (index < 0) {
            stack.add(SaveLinkKey(url))
        } else {
            stack.trimTo(index + 1)
            stack[index] = SaveLinkKey(url)
        }
    }

    /**
     * 저장 화면을 닫고 저장한 링크의 상세를 홈 위에 엽니다. 저장하기 전에 보던 탭의 화면은 남습니다.
     *
     * @param userLinkuId 저장한 사용자 링크 ID
     */
    fun finishSaveLink(userLinkuId: Long) {
        state.visibleStack.removeAll { it is SaveLinkKey }
        home.replaceWith(HomeKey, LinkDetailKey(userLinkuId))
        state.currentTab = HomeKey
    }

    // ===== 초대 =====

    /**
     * 초대 화면을 보던 화면 위에 엽니다. 이미 열린 초대 화면이 있으면 새 초대로 바꿉니다.
     *
     * @param token 초대 토큰. 링크에 토큰이 없었으면 빈 문자열
     */
    fun openInvitation(token: String) {
        openInvitation(InvitationKey(token))
    }

    /**
     * 초대 링크로 만든 키의 화면을 보던 화면 위에 엽니다. 이미 열린 초대 화면이 있으면 새 초대로 바꿉니다.
     *
     * @param key 열 초대 화면
     */
    fun openInvitation(key: InvitationKey) {
        if (isLoginOpen()) {
            // 가입하던 화면과 입력을 지우지 않도록 로그인 흐름 위에 쌓음
            state.entryStack.removeAll { it is InvitationKey }
            state.entryStack.add(key)
        } else {
            state.entryStack.replaceWith(key)
        }
    }

    /**
     * 초대를 수락한 뒤 파일 탭을 엽니다.
     *
     * 공유받은 폴더를 파일의 첫 화면이 보여 주므로 홈과 파일만 첫 화면으로 되돌리고, 다른 탭은 그대로 둡니다.
     */
    fun acceptInvitation() {
        state.entryStack.clear()
        fillTabs()
        home.trimTo(1)
        state.tabStacks.getValue(FileKey).trimTo(1)
        state.currentTab = FileKey
    }

    // ===== 로그인과 세션 =====

    /** 로그인을 확인한 뒤 진입 화면을 모두 닫고 홈을 엽니다. */
    fun enterMain() {
        state.entryStack.clear()
        fillTabs()
        state.currentTab = HomeKey
    }

    /**
     * 로그인 화면을 엽니다.
     *
     * 로그인하거나 가입하던 중이면 위에 열린 초대 화면만 닫아 보던 단계와 입력을 유지합니다.
     */
    fun openLogin() {
        if (isLoginOpen()) {
            state.entryStack.removeAll { it is InvitationKey }
        } else {
            endSession()
        }
    }

    /**
     * 세션이 끝난 뒤 이전 사용자의 화면을 모두 지우고 로그인 첫 화면을 엽니다.
     *
     * 화면의 ViewModel은 키가 스택에서 사라져야 정리되므로, 첫 화면만 남기지 않고 탭을 모두 비웁니다.
     */
    fun endSession() {
        state.tabStacks.values.forEach { stack -> stack.clear() }
        state.currentTab = HomeKey
        state.entryStack.replaceWith(LoginKey)
    }

    /** 로그인이나 가입 화면이 열려 있는지 확인합니다. 로그인 첫 화면은 흐름의 맨 아래에 항상 남아 있습니다. */
    private fun isLoginOpen(): Boolean = LoginKey in state.entryStack

    /** 비어 있는 탭에 첫 화면을 채웁니다. 로그인하기 전이거나 초대 링크로 앱을 처음 열었으면 탭이 비어 있습니다. */
    private fun fillTabs() {
        state.tabStacks.forEach { (tab, stack) -> if (stack.isEmpty()) stack.add(tab) }
    }
}

/** 아래에서부터 [size]개의 화면만 남깁니다. */
private fun NavBackStack<NavKey>.trimTo(size: Int) {
    while (this.size > size) removeAt(lastIndex)
}

/** 스택의 화면을 모두 [keys]로 바꿉니다. */
private fun NavBackStack<NavKey>.replaceWith(vararg keys: NavKey) {
    clear()
    addAll(keys)
}
