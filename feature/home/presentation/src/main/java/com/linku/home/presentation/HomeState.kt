package com.linku.home.presentation

import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.home.presentation.model.RecentLinksUiState

/**
 * 홈 화면이 표시하는 상태입니다. 추천 링크 목록은 [HomeViewModel.recommendedLinks]로 따로 제공합니다.
 *
 * @property jobId 상황 선택지를 정하는 직업 ID. 아직 조회하지 못했으면 `null`
 * @property recentLinks 최근 조회 링크 목록과 요청 단계
 * @property isRecommendMode `true`면 최근 링크 대신 추천 링크를 표시
 * @property needMoreForRecommendation 저장한 링크가 추천에 필요한 개수보다 적은지 여부
 * @property hasUnreadAlarm 읽지 않은 알림이 있는지 여부
 * @property clipboardCandidate 붙여넣기를 안내할 클립보드 링크. 안내할 링크가 없거나 확인 중이면 `null`
 * @property deletingLinkId 삭제를 요청 중인 사용자 링크 ID. 요청 중이 아니면 `null`
 */
internal data class HomeState(
    val jobId: Long? = null,
    val recentLinks: RecentLinksUiState = RecentLinksUiState(),
    val isRecommendMode: Boolean = false,
    val needMoreForRecommendation: Boolean = false,
    val hasUnreadAlarm: Boolean = false,
    val clipboardCandidate: ClipboardLinkCandidate? = null,
    val deletingLinkId: Long? = null,
)
