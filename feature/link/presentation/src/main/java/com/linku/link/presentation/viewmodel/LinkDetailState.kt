package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.domain.model.link.LinkResultInfo

/**
 * 링크 상세 화면의 상태입니다.
 *
 * @property linkDetail 조회한 링크 상세. 아직 받지 못했으면 `null`
 * @property isLoadFailed 보여 줄 상세가 없는 상태에서 조회에 실패했는지 여부
 * @property jobId 상황 후보를 정하는 사용자의 직업 ID. 이 화면에서 조회에 성공하기 전에는 `null`
 * @property categories 수정할 때 고를 수 있는 카테고리 목록. 불러오지 못했으면 빈 리스트
 * @property isUpdating 수정 요청이 진행 중인지 여부
 * @property isDeleting 삭제 요청이 진행 중인지 여부
 */
internal data class LinkDetailState(
    val linkDetail: LinkResultInfo? = null,
    val isLoadFailed: Boolean = false,
    val jobId: Long? = null,
    val categories: List<CategoryColorList> = emptyList(),
    val isUpdating: Boolean = false,
    val isDeleting: Boolean = false,
)
