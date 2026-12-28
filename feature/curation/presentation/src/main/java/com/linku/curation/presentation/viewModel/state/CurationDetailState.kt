package com.linku.curation.presentation.viewModel.state

import com.linku.core.presentation.text.UiText
import com.linku.curation.domain.usecase.MonthlyCurationDetail

/**
 * 월간 큐레이션 상세 화면의 상태
 *
 * @property month 보고 있는 큐레이션의 월 (`yyyy-MM` 형식). 로딩 중에도 제목에 쓰므로 처음부터 값이 있음
 * @property monthlyCurationDetail 서버에서 받은 상세 내용. 아직 받지 못했으면 `null`
 * @property nickname 큐레이션이 생성되지 않아 상세를 조회하지 않을 때 쓰는 사용자 닉네임
 * @property isLoading 조회 중 여부
 * @property errorMessage 조회 실패 문구. `null`이 아니면 오류 화면을 표시
 */
data class CurationDetailState(
    val month: String = "",
    val monthlyCurationDetail: MonthlyCurationDetail? = null,
    val nickname: String = "",
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null
)
