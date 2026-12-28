package com.linku.home.presentation

import com.linku.home.presentation.model.ClipboardLinkCandidate

/** 홈 화면에서 [HomeViewModel]이 처리하는 입력입니다. */
internal sealed interface HomeAction {

    /** 홈에 새로 들어와 읽지 않은 알림이 있는지 다시 확인해야 할 때 보냅니다. */
    data object OnEnter : HomeAction

    /** 화면이 다시 보여 최근 링크와 저장한 링크 수를 갱신해야 할 때 보냅니다. */
    data object OnResume : HomeAction

    /**
     * 앱에 진입하며 읽은 클립보드 링크가 바뀌었을 때 보냅니다.
     *
     * @property candidate 안내할 수 있는 링크와 복사 시각. 안내할 링크가 없으면 `null`
     */
    data class OnClipboardCandidateChange(val candidate: ClipboardLinkCandidate?) : HomeAction

    /**
     * 클립보드 링크 안내를 닫거나 링크를 저장 화면으로 넘겼을 때 보냅니다.
     *
     * @property candidate 안내하던 링크
     */
    data class OnClipboardBannerDismiss(val candidate: ClipboardLinkCandidate) : HomeAction

    /**
     * 추천에 사용할 감정을 골랐을 때 보냅니다. 선택을 해제할 때는 보내지 않습니다.
     *
     * @property emotionId 고른 감정 ID
     */
    data class OnEmotionSelect(val emotionId: Long) : HomeAction

    /**
     * 추천에 사용할 상황을 골랐을 때 보냅니다. 선택을 해제할 때는 보내지 않습니다.
     *
     * @property situationId 고른 상황 ID
     */
    data class OnSituationSelect(val situationId: Long) : HomeAction

    /**
     * 고른 조건으로 추천을 요청할 때 보냅니다. 같은 조건이어도 다시 조회합니다.
     *
     * @property emotionId 고른 감정 ID
     * @property situationId 고른 상황 ID
     */
    data class OnRecommendClick(val emotionId: Long, val situationId: Long) : HomeAction

    /** 추천을 끝내고 최근 링크로 돌아갈 때 보냅니다. */
    data object OnRecommendModeExit : HomeAction

    /** 추천 링크가 하나 이상 화면에 표시됐을 때 보냅니다. */
    data object OnRecommendationShow : HomeAction

    /** 추천 목록의 링크를 눌렀을 때 보냅니다. */
    data object OnRecommendedLinkClick : HomeAction

    /** 최근 링크를 불러오지 못해 다시 시도할 때 보냅니다. */
    data object OnRecentLinksRetry : HomeAction

    /**
     * 링크를 삭제할 때 보냅니다. 다른 링크를 삭제하는 중이면 무시합니다.
     *
     * @property userLinkuId 삭제할 사용자 링크 ID
     */
    data class OnLinkDelete(val userLinkuId: Long) : HomeAction
}
