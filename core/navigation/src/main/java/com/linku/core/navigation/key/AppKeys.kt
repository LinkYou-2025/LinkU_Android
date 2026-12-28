package com.linku.core.navigation.key

import androidx.navigation3.runtime.NavKey
import java.util.UUID
import kotlinx.serialization.Serializable

/**
 * 하단 탭의 첫 화면을 나타내는 키입니다. 다른 화면의 키와 구분해 탭을 고르고 하단 바를 보일 때 사용합니다.
 */
@Serializable
sealed interface TabKey : NavKey

/** 자동 로그인을 확인하는 시작 화면 */
@Serializable
data object SplashKey : NavKey

/**
 * 공유폴더 초대를 처리하는 화면
 *
 * @property token 초대 토큰. 링크에 토큰이 없으면 빈 문자열. 로그에 남기지 않음
 * @property id 초대를 열 때마다 새로 만드는 값. 같은 링크를 다시 열어도 앞선 결과를 쓰지 않도록 화면을
 * 구분하는 데 사용
 */
@Serializable
data class InvitationKey(
    val token: String = "",
    val id: String = UUID.randomUUID().toString(),
) : NavKey {
    // 화면 구분자와 오류 메시지에 쓰이므로 토큰을 뺌
    override fun toString(): String = "InvitationKey(id=$id)"
}
