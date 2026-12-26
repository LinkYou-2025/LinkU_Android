package com.linku.navigation

import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Size
import com.linku.core.designsystem.preset.NavigationBarStyle

/*
* 메인 레이아웃의 바텀 내비게이션 바에 사용되는 아이템.
* */
enum class LinkuNavigationItem(
    /*
    * title: 아이템 이름, 보일 화면.
    * icon: 아이템 아이콘
    * size: 표시 비율 계산에 사용할 아이콘 원본 크기
    * magnification: 아이콘의 배율
    * */
    val title: String,
    @DrawableRes val icon: Int,
    val size: Size,
    val magnification: Float,
) {

    HOME(
        title = "홈",
        icon = NavigationBarStyle.home.icon,
        size = NavigationBarStyle.home.size,
        magnification = NavigationBarStyle.home.magnification,
    ),

    FILE(
        title = "파일",
        icon = NavigationBarStyle.file.icon,
        size = NavigationBarStyle.file.size,
        magnification = NavigationBarStyle.file.magnification,
    ),

    CURATION(
        title = "큐레이션",
        icon = NavigationBarStyle.curation.icon,
        size = NavigationBarStyle.curation.size,
        magnification = NavigationBarStyle.curation.magnification,
    ),

    MY_PAGE(
        title = "마이",
        icon = NavigationBarStyle.myPage.icon,
        size = NavigationBarStyle.myPage.size,
        magnification = NavigationBarStyle.myPage.magnification,
    )

}