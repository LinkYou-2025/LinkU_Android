package com.linku.curation.presentation.viewModel.action

/** 월별 큐레이션 모아보기 화면에서 ViewModel에 처리를 맡기는 사용자 입력입니다. */
sealed interface CurationHistoryAction {
    /** 이전 연도 화살표 클릭 */
    data object ClickPrev : CurationHistoryAction

    /** 다음 연도 화살표 클릭 */
    data object ClickNext : CurationHistoryAction
}
