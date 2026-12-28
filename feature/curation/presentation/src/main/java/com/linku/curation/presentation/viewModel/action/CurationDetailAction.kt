package com.linku.curation.presentation.viewModel.action

import com.linku.curation.domain.model.RecommendLink

/** 월간 큐레이션 상세 화면에서 ViewModel에 처리를 맡기는 사용자 입력입니다. */
sealed interface CurationDetailAction {
    /** 추천 링크 카드 클릭. 링크 종류에 따라 여는 방법이 달라짐 */
    data class ClickLink(val link: RecommendLink) : CurationDetailAction

    /** 오류 화면의 재시도 버튼 클릭 */
    data object Retry : CurationDetailAction
}
