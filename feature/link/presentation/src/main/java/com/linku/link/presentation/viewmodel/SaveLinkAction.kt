package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.link.TempImageFile

/** 링크 저장 화면에서 [SaveLinkViewModel]이 처리하는 입력입니다. */
internal sealed interface SaveLinkAction {

    /**
     * 다른 앱의 공유나 클립보드 안내로 URL을 받았을 때 보냅니다.
     *
     * 화면이 열린 채 다른 URL을 받으면 작성하던 내용을 새 URL만 채운 내용으로 바꿉니다. 마지막으로 받은
     * URL과 같으면 무시합니다.
     *
     * @property url 이동 인자로 받은 URL. 받은 URL이 없으면 빈 문자열
     */
    data class OnUrlReceive(val url: String) : SaveLinkAction

    /**
     * 이미지를 골라 파일로 옮겼을 때 보냅니다.
     *
     * @property image 첨부할 이미지 파일
     */
    data class OnImageSelect(val image: TempImageFile) : SaveLinkAction

    /** 고른 이미지를 뺄 때 보냅니다. */
    data object OnImageDelete : SaveLinkAction

    /**
     * URL 입력이 바뀔 때마다 보냅니다.
     *
     * @property url 입력한 URL
     */
    data class OnUrlChange(val url: String) : SaveLinkAction

    /**
     * 제목 입력이 바뀔 때마다 보냅니다.
     *
     * @property title 입력한 제목
     */
    data class OnTitleChange(val title: String) : SaveLinkAction

    /**
     * 메모 입력이 바뀔 때마다 보냅니다.
     *
     * @property memo 입력한 메모
     */
    data class OnMemoChange(val memo: String) : SaveLinkAction

    /**
     * 감정을 고르거나 해제할 때 보냅니다.
     *
     * @property emotionId 고른 감정 ID. 선택을 해제하면 `null`
     */
    data class OnEmotionSelect(val emotionId: Long?) : SaveLinkAction

    /**
     * 상황을 눌렀을 때 보냅니다. 이미 고른 상황을 누르면 선택을 해제합니다.
     *
     * @property situationId 누른 상황 ID
     */
    data class OnSituationClick(val situationId: Long) : SaveLinkAction

    /** 작성한 링크를 저장할 때 보냅니다. */
    data object OnSaveClick : SaveLinkAction
}
