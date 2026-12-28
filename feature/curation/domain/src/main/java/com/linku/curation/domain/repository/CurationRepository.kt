package com.linku.curation.domain.repository

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.curation.domain.model.CurationDetail
import com.linku.curation.domain.model.History
import com.linku.curation.domain.model.KeyWord
import com.linku.curation.domain.model.LinkByKeyWord
import com.linku.curation.domain.model.MyLatestCuration
import com.linku.curation.domain.model.MyTopTag
import com.linku.curation.domain.model.RecommendLink
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.model.UnreadLink

interface CurationRepository {

    // 큐레이션 섹션 목록 조회
    suspend fun getSections(month: String? = null): AppResult<List<SectionItem>, DataError.Network>

    // 큐레이션 추천 링크 목록 조회
    suspend fun getRecommendLinks(curationId: Long): AppResult<List<RecommendLink>, DataError.Network>

    // 나의 최신 큐레이션 조회
    suspend fun getLatestCuration(): AppResult<MyLatestCuration, DataError.Network>

    // 큐레이션 히스토리 목록 조회
    suspend fun getHistory(year: Int? = null): AppResult<List<History>, DataError.Network>

    // 큐레이션 상세 조회
    suspend fun getCurationDetail(curationId: Long): AppResult<CurationDetail, DataError.Network>

    // 저번 달 미열람 링크 조회
    suspend fun getUnreadLink(): AppResult<List<UnreadLink>, DataError.Network>

    // 월별 상위 태그 조회
    suspend fun getMyTopTags(month: String, limit: Int = 3): AppResult<List<MyTopTag>, DataError.Network>

    // 같은 직업 유저들의 해당 월 저장 링크 상위 키워드 조회
    suspend fun getJobTopKeywords(month: String, limit: Int = 10): AppResult<List<KeyWord>, DataError.Network>

    // 키워드 -> 링크 목록 조회
    suspend fun getLinksByKeyword(keyword: String): AppResult<List<LinkByKeyWord>, DataError.Network>

}
