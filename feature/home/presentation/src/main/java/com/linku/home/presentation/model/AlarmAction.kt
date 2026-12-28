package com.linku.home.presentation.model

import com.linku.core.domain.model.alarm.AlarmSummary

/** 알림함 화면에서 처리하는 입력입니다. */
internal sealed interface AlarmAction {

    /** 알림함에 들어와 목록을 다시 불러올 때 보냅니다. */
    data object OnEnter : AlarmAction

    /** 목록을 당겨 새로고침할 때 보냅니다. */
    data object OnRefresh : AlarmAction

    /**
     * 알림을 눌렀을 때 보냅니다.
     *
     * @property alarm 누른 알림
     */
    data class OnAlarmClick(val alarm: AlarmSummary) : AlarmAction
}
