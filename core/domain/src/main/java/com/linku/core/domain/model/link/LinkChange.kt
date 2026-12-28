package com.linku.core.domain.model.link

/** 서버에 반영된 저장 링크의 변경입니다. 링크 목록을 가진 화면이 받아 목록을 맞춥니다. */
sealed interface LinkChange {

    /** 변경된 사용자 저장 링크의 ID */
    val userLinkuId: Long

    /**
     * 링크가 삭제됨
     *
     * @property userLinkuId 삭제된 사용자 저장 링크의 ID
     */
    data class Deleted(override val userLinkuId: Long) : LinkChange

    /**
     * 링크의 제목, 메모, 이미지, 분류 등이 수정됨
     *
     * @property userLinkuId 수정된 사용자 저장 링크의 ID
     */
    data class Updated(override val userLinkuId: Long) : LinkChange
}
