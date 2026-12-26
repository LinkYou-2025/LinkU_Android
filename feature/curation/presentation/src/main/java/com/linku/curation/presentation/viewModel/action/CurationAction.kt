package com.linku.curation.presentation.viewModel.action

/** 큐레이션 메인 화면에서 ViewModel에 처리를 맡기는 사용자 입력입니다. */
sealed interface CurationAction {
    /** 오류 화면의 재시도 버튼 클릭 */
    data object Retry : CurationAction
}
