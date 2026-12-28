package com.linku.navigation

import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LinkuRoute
import com.linku.link.presentation.navigation.LinkRoute

/**
 * [AppNavigator]의 앱 구현입니다. 기능 모듈의 이동 요청을 앱 내비게이션으로 옮깁니다.
 *
 * @property appState 내비게이션과 셸 UI 상태를 제공하는 [AppState]
 */
internal class AppNavigatorImpl(
    private val appState: AppState,
) : AppNavigator {

    override fun navigateToLinkDetail(userLinkuId: Long) {
        appState.navigateToLinkDetail(userLinkuId)
    }

    override fun navigateToSaveLink() {
        appState.requestSaveLink()
    }

    override fun navigateToSaveLinkWithUrl(url: String) {
        appState.navigateToSaveLinkWithUrl(url)
    }

    override fun navigateToSharedLinkDetail(
        title: String,
        url: String,
        imageUrl: String?,
        tags: List<String>,
        categoryId: Long?,
    ) {
        appState.navigator.navigate(
            LinkRoute.sharedLinkDetail(title, url, imageUrl, tags, categoryId),
        )
    }

    override fun navigateToAlarm() {
        appState.navigator.navigate(LinkuRoute.ALARM)
    }

    override fun navigateToCurationFromAlarm(curationId: Long) {
        navigateToCurationFromAlarm(appState.navigator, curationId)
    }
}
