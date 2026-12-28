package com.linku.file.presentation.deeplink

import com.linku.file.presentation.navigation.FileInitialLocation

/** 초대를 처리한 결과로 초대 화면이 한 번만 수행할 이동과 안내입니다. */
internal sealed interface InvitationEvent {

    /**
     * 초대를 수락해 파일 화면을 열어야 함
     *
     * @property location 파일 화면이 처음 열 위치
     * @property isRefreshFailed 수락은 했지만 공유폴더 목록을 불러오지 못했는지 여부. `true`면 안내함
     */
    data class OpenFile(
        val location: FileInitialLocation,
        val isRefreshFailed: Boolean = false,
    ) : InvitationEvent

    /**
     * 로그인한 뒤 이어서 처리해야 함
     *
     * @property token 로그인한 뒤 다시 처리할 초대 토큰
     * @property isSessionExpired 수락을 요청했다가 인증이 거절됐는지 여부. `true`면 로그인이 필요하다고 안내함
     */
    data class LoginRequired(
        val token: String,
        val isSessionExpired: Boolean,
    ) : InvitationEvent {
        // 이벤트를 문자열로 바꿔도 초대 토큰이 드러나지 않게 함
        override fun toString(): String = "LoginRequired(isSessionExpired=$isSessionExpired)"
    }

    /**
     * 초대를 수락하지 못해 안내하고 초대 화면을 떠나야 함
     *
     * @property reason 안내 문구를 정할 실패 이유
     * @property isLoggedIn 로그인한 상태인지 여부. `true`면 홈, `false`면 로그인 화면으로 이동함
     */
    data class Failed(
        val reason: InvitationFailureReason,
        val isLoggedIn: Boolean,
    ) : InvitationEvent
}

/** 초대를 수락하지 못한 이유입니다. */
internal enum class InvitationFailureReason {
    /** 만료되었거나 잘못된 초대, 또는 토큰이 없는 링크 */
    INVALID,

    /** 네트워크 문제 */
    NETWORK,

    /** 그 밖의 오류 */
    UNKNOWN,
}
