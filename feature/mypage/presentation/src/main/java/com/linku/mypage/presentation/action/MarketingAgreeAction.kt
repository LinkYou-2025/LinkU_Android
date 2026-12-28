package com.linku.mypage.presentation.action

/** 마케팅 수신 동의 화면에서 ViewModel에 처리를 맡기는 입력입니다. */
internal sealed interface MarketingAgreeAction {
    /** 서버에 저장된 동의 상태 조회 */
    data object InitialLoad : MarketingAgreeAction

    /** 동의 상태 전환 */
    data object ToggleMarketingAgree : MarketingAgreeAction
}
