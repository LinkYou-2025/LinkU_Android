package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.link.TempImageFile

/** 링크 상세 화면에서 [LinkDetailViewModel]이 처리하는 입력입니다. */
internal sealed interface LinkDetailAction {

    /** 상세를 불러오지 못해 다시 시도할 때 보냅니다. */
    data object OnRetryClick : LinkDetailAction

    /**
     * 편집한 내용을 저장할 때 보냅니다. 저장된 값과 달라진 항목만 서버에 반영합니다.
     *
     * @property image 새로 고른 이미지. 바꾸지 않으면 `null`
     * @property title 편집한 제목
     * @property memo 편집한 메모. 빈 문자열이면 기존 메모를 삭제하고, `null`이면 바꾸지 않음
     * @property categoryId 고른 카테고리 ID
     * @property emotionId 고른 감정 ID
     * @property situationIdToUpdate 사용자가 새로 고른 상황 ID. 바꾸지 않았으면 `null`
     */
    data class OnEditSubmit(
        val image: TempImageFile?,
        val title: String,
        val memo: String?,
        val categoryId: Long?,
        val emotionId: Long?,
        val situationIdToUpdate: Long?,
    ) : LinkDetailAction

    /** 편집하며 고른 이미지를 읽지 못해 저장할 수 없을 때 보냅니다. */
    data object OnImageReadFail : LinkDetailAction

    /** 링크 삭제를 확인했을 때 보냅니다. 이미 삭제하는 중이면 무시합니다. */
    data object OnDeleteConfirm : LinkDetailAction
}
