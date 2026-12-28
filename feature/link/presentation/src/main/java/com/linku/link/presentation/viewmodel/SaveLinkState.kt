package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.link.TempImageFile

/**
 * 링크 저장 화면의 입력과 저장 상태입니다.
 *
 * @property image 사용자가 고른 이미지. 고르지 않았으면 `null`
 * @property url 저장할 링크 URL
 * @property title 링크 제목. 비어 있으면 서버가 제목을 정함
 * @property memo 메모
 * @property selectedEmotionId 고른 감정 ID. 고르지 않았으면 `null`
 * @property selectedSituationId 고른 상황 ID. 고르지 않았으면 `null`
 * @property jobId 상황 목록을 정하는 사용자의 직업 ID. 아직 모르면 `null`
 * @property isSaving 저장 요청이 진행 중인지 여부
 */
internal data class SaveLinkState(
    val image: TempImageFile? = null,
    val url: String = "",
    val title: String = "",
    val memo: String = "",
    val selectedEmotionId: Long? = null,
    val selectedSituationId: Long? = null,
    val jobId: Long? = null,
    val isSaving: Boolean = false,
) {
    /** 저장 버튼을 누를 수 있는지 여부. URL이 비었거나 저장 중이면 누를 수 없음 */
    val isSaveButtonEnabled: Boolean
        get() = url.isNotBlank() && !isSaving
}
