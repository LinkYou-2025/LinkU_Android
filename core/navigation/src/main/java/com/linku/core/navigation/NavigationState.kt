package com.linku.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.TabKey

/**
 * 앱이 연 화면의 기록입니다. 탭마다 스택을 하나씩 두고, 탭에 속하지 않는 화면은 진입 스택에 둡니다.
 *
 * 스플래시나 로그인이 진입 스택에 있으면 탭 스택은 모두 비어 있습니다. 앱을 쓰는 중에 연 초대는 진입 스택에
 * 쌓여 보던 탭을 덮습니다. 기록은 [AppNavigator]만 바꾸고, 다른 곳에서는 읽기만 합니다.
 *
 * @param currentTab 보고 있는 탭의 저장소
 * @property tabStacks 탭별 스택. 로그인하기 전에는 모두 비어 있음
 * @property entryStack 스플래시, 로그인, 초대 화면의 스택. 탭을 보고 있으면 비어 있음
 */
@Stable
class NavigationState internal constructor(
    currentTab: MutableState<TabKey>,
    internal val tabStacks: Map<TabKey, NavBackStack<NavKey>>,
    internal val entryStack: NavBackStack<NavKey>,
) {
    /** 보고 있는 탭입니다. 진입 스택의 화면이 탭을 덮고 있어도 바뀌지 않습니다. */
    var currentTab: TabKey by currentTab
        internal set

    /** 사용자에게 보이는 화면의 키입니다. 토큰이나 URL이 들어 있을 수 있으므로 로그에 남기지 않습니다. */
    val currentKey: NavKey
        get() = visibleStack.last()

    /** 스플래시, 로그인, 초대처럼 탭에 속하지 않는 화면이 보이는지 여부입니다. */
    val isEntryVisible: Boolean
        get() = entryStack.isNotEmpty()

    /** 탭의 첫 화면이 채워져 있는지 여부입니다. 로그인한 뒤부터 세션이 끝날 때까지 `true`입니다. */
    val hasTabs: Boolean
        get() = tabStacks.getValue(HomeKey).isNotEmpty()

    /** 새 화면이 쌓이는 스택입니다. */
    internal val visibleStack: NavBackStack<NavKey>
        get() = if (isEntryVisible) entryStack else tabStacks.getValue(currentTab)

    /**
     * 뒤로 가기로 이어지는 순서대로 놓은 스택입니다. 비어 있지 않은 마지막 스택의 맨 위가 보이는 화면입니다.
     */
    internal val stacksInBackOrder: List<NavBackStack<NavKey>>
        get() = buildList {
            // 다른 탭의 첫 화면에서 뒤로 가면 홈이 나오도록 홈을 항상 맨 아래에 둠
            add(tabStacks.getValue(HomeKey))
            if (currentTab != HomeKey) add(tabStacks.getValue(currentTab))
            add(entryStack)
        }
}

/**
 * [NavigationState]를 만들고, 화면이 다시 만들어지거나 프로세스가 종료되어도 기록을 복원합니다.
 *
 * @param startKey 앱을 새로 시작할 때 처음 보일 화면. 저장된 기록이 있으면 쓰지 않음
 * @return 기억된 [NavigationState]
 */
@Composable
fun rememberNavigationState(startKey: NavKey): NavigationState {
    val currentTab = rememberSerializable(stateSerializer = TabKey.serializer()) {
        mutableStateOf<TabKey>(HomeKey)
    }

    val home = rememberNavBackStack()
    val file = rememberNavBackStack()
    val curation = rememberNavBackStack()
    val myPage = rememberNavBackStack()
    val entry = rememberNavBackStack(startKey)

    return remember(currentTab, home, file, curation, myPage, entry) {
        NavigationState(
            currentTab = currentTab,
            tabStacks = mapOf(
                HomeKey to home,
                FileKey to file,
                CurationKey to curation,
                MyPageKey to myPage,
            ),
            entryStack = entry,
        )
    }
}
