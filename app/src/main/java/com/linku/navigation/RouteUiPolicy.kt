package com.linku.navigation

import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.SocialTermsKey
import com.linku.core.navigation.key.SplashKey
import com.linku.core.navigation.key.TabKey

/**
 * 현재 화면에서 하단 바를 보일지 정합니다.
 *
 * 하단 바는 네 탭의 첫 화면에서만 보이며, 어떤 경로로 들어왔든 같은 화면이면 같은 값을 돌려줍니다.
 *
 * @param key 현재 화면의 키
 * @return 하단 바를 보이면 `true`
 */
internal fun showsNavigationBar(key: NavKey): Boolean = key is TabKey

/**
 * 시스템 바 아이콘의 색입니다.
 *
 * @property statusBarDarkIcons `true`면 상태 바 아이콘이 검은색, `false`면 흰색
 * @property navigationBarDarkIcons `true`면 시스템 내비게이션 바 아이콘이 검은색, `false`면 흰색
 */
internal data class SystemBarIconPolicy(
    val statusBarDarkIcons: Boolean,
    val navigationBarDarkIcons: Boolean,
)

/**
 * 현재 화면의 배경에 맞는 시스템 바 아이콘 색을 정합니다.
 *
 * @param key 현재 화면의 키
 * @return 해당 화면의 [SystemBarIconPolicy]
 */
internal fun systemBarIconPolicyOf(key: NavKey): SystemBarIconPolicy = when (key) {
    // 화면 전체가 그라데이션임
    SplashKey,
    LoginKey -> SystemBarIconPolicy(
        statusBarDarkIcons = false,
        navigationBarDarkIcons = false,
    )

    // 상단은 그라데이션이고, 아래는 파일의 흰 하단 바나 약관 동의의 흰 시트임
    FileKey,
    is SocialTermsKey -> SystemBarIconPolicy(
        statusBarDarkIcons = false,
        navigationBarDarkIcons = true,
    )

    else -> SystemBarIconPolicy(
        statusBarDarkIcons = true,
        navigationBarDarkIcons = true,
    )
}
