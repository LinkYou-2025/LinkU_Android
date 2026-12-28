package com.linku.core.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.model.link.LinkCheckResult
import com.linku.core.domain.model.link.LinkResultInfo
import com.linku.core.domain.model.link.LinkSimpleInfo
import com.linku.core.domain.model.link.RecommendationPage
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.model.link.TempImageFile
import com.linku.core.domain.model.search.LinkuSearchInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import kotlinx.coroutines.flow.Flow

interface LinkuRepository {
    /**
     * 링크의 삭제와 수정이 서버에서 성공한 뒤에 알리는 흐름입니다.
     *
     * 이전 변경은 다시 전달하지 않습니다. 나중에 만들어진 화면은 최신 목록을 새로 조회합니다.
     */
    val linkChanges: Flow<LinkChange>

    /**
     * 링크를 저장합니다.
     *
     * @param image 대표 이미지. `null`이면 서버가 링크의 이미지를 사용
     * @param url 저장할 URL
     * @param title 제목. `null`이거나 비어 있으면 보내지 않음
     * @param memo 메모. `null`이거나 비어 있으면 보내지 않음
     * @param emotionId 고른 감정 ID. 고르지 않았으면 `null`
     * @param situationId 고른 상황 ID. 고르지 않았으면 `null`
     * @return 저장한 링크 또는 저장하지 못한 이유
     */
    suspend fun saveNewLink(
        image: TempImageFile?,
        url: String,
        title: String?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
    ): AppResult<LinkSimpleInfo, SaveLinkError>

    /**
     * 저장할 수 있는 링크인지와 이미 저장했는지를 확인합니다.
     *
     * @param url 확인할 URL
     * @return 저장 이력 또는 저장할 수 없는 이유
     */
    suspend fun checkLink(url: String): AppResult<LinkCheckResult, SaveLinkError>

    // 링크 추천
    suspend fun recommendLinks(
        situationId: Long,
        emotionId: Long,
        cursor: String? = null,
        size: Int = 5,
    ): AppResult<RecommendationPage, DataError.Network>

    // 최근 조회 링크 조회(10개)
    suspend fun getRecentLinks(limit: Int = 10): AppResult<List<LinkSimpleInfo>, DataError.Network>

    // 링크 상세 보기
    suspend fun getLinkDetail(userLinkuId: Long): AppResult<LinkResultInfo, DataError.Network>

    /**
     * 사용자가 저장한 링크에서 전달된 필드만 수정합니다.
     *
     * nullable 변경값의 `null`은 해당 필드를 변경하지 않는다는 의미입니다. 메모는
     * 빈 문자열을 전달하여 기존 값을 삭제할 수 있으므로 `null`과 빈 문자열을 구분합니다.
     *
     * @param userLinkuId 수정할 사용자 저장 링크 ID
     * @param image 새로 등록할 이미지. `null`이면 이미지를 변경하지 않습니다.
     * @param memo 변경할 메모. `null`이면 변경하지 않고, 빈 문자열이면 기존 메모를 삭제합니다.
     * @param emotionId 변경할 감정 ID. `null`이면 변경하지 않습니다.
     * @param situationId 변경할 상황 ID. `null`이면 변경하지 않습니다.
     * @param categoryId 변경할 카테고리 ID. `null`이면 변경하지 않습니다.
     * @param title 변경할 제목. `null`이면 변경하지 않습니다.
     * @return 수정된 링크 상세 정보 또는 실패의 원인
     */
    suspend fun updateLink(
        userLinkuId: Long,
        image: TempImageFile?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
        categoryId: Long?,
        title: String?,
    ): AppResult<LinkResultInfo, DataError.Network>

    // 링크 삭제
    suspend fun deleteLink(userLinkuId: Long): EmptyResult<DataError.Network>

    // 링크 검색
    fun searchLinks(searchQuery: String): Flow<PagingData<LinkuSearchInfo>>
}
