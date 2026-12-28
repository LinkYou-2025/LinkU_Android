package com.linku.mypage.presentation.action

import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Purpose

/** 맞춤 정보의 목적과 관심사 화면이 `SharedCustomInfoViewModel`에 처리를 맡기는 입력입니다. */
internal sealed interface CustomInfoAction {

    /**
     * 고른 목적을 저장하고 관심사로 넘어갈 때 보냅니다.
     *
     * @property selected 고른 목적
     */
    data class OnPurposesSubmit(val selected: Set<Purpose>) : CustomInfoAction

    /**
     * 고른 관심사를 저장하고 설정을 마칠 때 보냅니다.
     *
     * @property selected 고른 관심사
     */
    data class OnInterestsSubmit(val selected: Set<Interest>) : CustomInfoAction
}
