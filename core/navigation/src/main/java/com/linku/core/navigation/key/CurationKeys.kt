package com.linku.core.navigation.key

import androidx.navigation3.runtime.NavKey
import java.time.YearMonth
import kotlinx.serialization.Serializable

/** 큐레이션 탭의 첫 화면 */
@Serializable
data object CurationKey : TabKey

/**
 * 월별 큐레이션 상세 화면
 *
 * @property month 큐레이션의 월 (`yyyy-MM` 형식)
 * @property curationId 보여 줄 큐레이션 ID
 */
@Serializable
data class CurationDetailKey(val month: String, val curationId: Long) : NavKey

/**
 * 월별 키워드 상세 화면
 *
 * @property month 키워드를 모은 월 (`yyyy-MM` 형식)
 */
@Serializable
data class CurationKeywordDetailKey(val month: String) : NavKey

/**
 * 키워드가 달린 링크 목록 화면
 *
 * @property keyword 인코딩하지 않은 키워드
 */
@Serializable
data class CurationKeywordLinksKey(val keyword: String) : NavKey

/** 다시 볼 링크를 모은 리마인드 화면 */
@Serializable
data object CurationRemindKey : NavKey

/**
 * 지난 큐레이션을 월별로 모아 보는 화면
 *
 * @property year 처음 보여 줄 연도
 */
@Serializable
data class CurationHistoryKey(val year: Int) : NavKey

/**
 * 이번 달 큐레이션 상세 화면의 키를 만듭니다. 알림에는 월 정보가 없어 기기의 현재 월을 사용합니다.
 *
 * @param curationId 알림이 가리키는 큐레이션 ID
 */
fun currentMonthCurationKey(curationId: Long): CurationDetailKey =
    CurationDetailKey(month = YearMonth.now().toString(), curationId = curationId)
