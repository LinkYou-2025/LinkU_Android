package com.linku

import com.linku.core.domain.model.alarm.AlarmType
import com.linku.file.presentation.navigation.FileInitialLocation

/** 앱의 틀과 이동 연결, Activity가 [MainViewModel]에 처리를 맡기는 입력입니다. */
sealed interface MainAction {

    /** 앱 화면이 처음 만들어질 때 보냅니다. */
    data object OnAppStart : MainAction

    /**
     * 자동 로그인이나 로그인에 성공했을 때, 또는 로그인된 채 초대로 바로 들어왔을 때 보냅니다.
     *
     * 이미 인증을 마친 것으로 표시했으면 로그인 직후의 조회를 되풀이하지 않습니다.
     */
    data object OnAuthenticated : MainAction

    /**
     * 로그인한 화면이 저장된 기록에서 복원되었을 때 보냅니다.
     *
     * 종료된 동안 세션이 끝났을 수 있어 [OnAuthenticated]와 달리 저장된 로그인 상태를 먼저 확인합니다.
     */
    data object OnSessionRestore : MainAction

    /** 닉네임을 보여 주는 화면에 들어왔을 때 보냅니다. */
    data object OnNicknameScreenEnter : MainAction

    /** 홈에 들어왔을 때 보냅니다. 푸시 알림을 허용할지 처음 한 번만 묻습니다. */
    data object OnHomeEnter : MainAction

    /** 푸시 안내창에서 허용을 눌렀을 때 보냅니다. */
    data object OnPushAlarmAllow : MainAction

    /** 푸시 안내창을 닫거나 거절했을 때 보냅니다. */
    data object OnPushAlarmDeny : MainAction

    /**
     * 푸시 알림을 눌러 앱에 들어왔을 때 보냅니다.
     *
     * @property type 알림 종류
     * @property targetId 이동할 대상의 ID
     * @property alarmId 읽음으로 바꿀 알림 ID. 알 수 없으면 `null`
     */
    data class OnNotificationOpen(
        val type: AlarmType,
        val targetId: Long,
        val alarmId: Long?,
    ) : MainAction

    /**
     * 외부 앱이 텍스트를 공유했을 때 보냅니다.
     *
     * @property text 공유 본문. 본문 없이 공유했으면 `null`
     */
    data class OnSharedTextReceive(val text: String?) : MainAction

    /** 보류한 공유 URL로 저장 화면을 열 때 보냅니다. */
    data object OnSharedUrlOpen : MainAction

    /** 외부 공유로 시작한 앱 진입을 확인했을 때 보냅니다. 다음 진입부터 클립보드를 다시 읽습니다. */
    data object OnShareEntryHandle : MainAction

    /**
     * 로그인해야 처리할 수 있는 초대를 받았을 때 보냅니다. 프로세스가 종료돼도 남습니다.
     *
     * @property token 공유폴더 초대 토큰. 로그에 남기지 않음
     */
    data class OnInvitationPostpone(val token: String) : MainAction

    /**
     * 초대를 수락해 파일 화면을 열 때 보냅니다.
     *
     * @property location 파일 화면이 처음 열 위치
     */
    data class OnInvitationAccept(val location: FileInitialLocation) : MainAction
}
