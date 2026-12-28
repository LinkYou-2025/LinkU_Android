package com.linku.navigation

import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Size
import com.linku.core.designsystem.preset.NavigationBarStyle
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.TabKey

/*
* 메인 레이아웃의 바텀 내비게이션 바에 사용되는 아이템.
* */
enum class LinkuNavigationItem(
    /*
    * key: 눌렀을 때 열 탭
    * title: 아이템 이름, 보일 화면.
    * icon: 아이템 아이콘
    * size: 표시 비율 계산에 사용할 아이콘 원본 크기
    * magnification: 아이콘의 배율
    * */
    val key: TabKey,
    val title: String,
    @DrawableRes val icon: Int,
    val size: Size,
    val magnification: Float,
) {

    HOME(
        key = HomeKey,
        title = "홈",
        icon = NavigationBarStyle.home.icon,
        size = NavigationBarStyle.home.size,
        magnification = NavigationBarStyle.home.magnification,
    ),

    FILE(
        key = FileKey,
        title = "파일",
        icon = NavigationBarStyle.file.icon,
        size = NavigationBarStyle.file.size,
        magnification = NavigationBarStyle.file.magnification,
    ),

    CURATION(
        key = CurationKey,
        title = "큐레이션",
        icon = NavigationBarStyle.curation.icon,
        size = NavigationBarStyle.curation.size,
        magnification = NavigationBarStyle.curation.magnification,
    ),

    MY_PAGE(
        key = MyPageKey,
        title = "마이",
        icon = NavigationBarStyle.myPage.icon,
        size = NavigationBarStyle.myPage.size,
        magnification = NavigationBarStyle.myPage.magnification,
    )

}