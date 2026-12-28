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
import com.linku.core.domain.result.onSuccess
import com.linku.core.domain.usecase.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** 저장 API로 전달된 요청 한 건을 기록하는 테스트용 값입니다. */
data class SaveLinkRequest(
    val image: TempImageFile?,
    val url: String,
    val title: String?,
    val memo: String?,
    val emotionId: Long?,
    val situationId: Long?,
)

/** 수정 API로 전달된 요청 한 건을 기록하는 테스트용 값입니다. */
data class UpdateLinkRequest(
    val userLinkuId: Long,
    val image: TempImageFile?,
    val memo: String?,
    val emotionId: Long?,
    val situationId: Long?,
    val categoryId: Long?,
    val title: String?,
)

/**
 * 요청을 기록하고 미리 정한 결과를 돌려주는 테스트용 [LinkuRepository]입니다.
 *
 * 삭제와 수정이 성공하면 실제 저장소처럼 [linkChanges]로 알립니다.
 */
class FakeLinkuRepository : LinkuRepository {
    override val linkChanges = MutableSharedFlow<LinkChange>(extraBufferCapacity = 64)

    val saveRequests = mutableListOf<SaveLinkRequest>()
    val updateRequests = mutableListOf<UpdateLinkRequest>()

    /** 삭제를 요청한 사용자 링크 ID 목록입니다. */
    val deleteRequests = mutableListOf<Long>()
    var recentLinksRequestCount = 0
    var detailRequestCount = 0

    var onSaveNewLink: suspend (SaveLinkRequest) -> AppResult<LinkSimpleInfo, SaveLinkError> = { unused() }
    var onCheckLink: suspend (url: String) -> AppResult<LinkCheckResult, SaveLinkError> =
        { AppResult.Success(LinkCheckResult.Available) }
    var onRecommendLinks: suspend (cursor: String?) -> AppResult<RecommendationPage, DataError.Network> = { unused() }
    var onGetRecentLinks: suspend () -> AppResult<List<LinkSimpleInfo>, DataError.Network> = { unused() }
    var onGetLinkDetail: suspend (userLinkuId: Long) -> AppResult<LinkResultInfo, DataError.Network> = { unused() }
    var onUpdateLink: suspend (UpdateLinkRequest) -> AppResult<LinkResultInfo, DataError.Network> = { unused() }
    var onDeleteLink: suspend (userLinkuId: Long) -> EmptyResult<DataError.Network> = { AppResult.Success(Unit) }

    override suspend fun saveNewLink(
        image: TempImageFile?,
        url: String,
        title: String?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
    ): AppResult<LinkSimpleInfo, SaveLinkError> {
        val request = SaveLinkRequest(image, url, title, memo, emotionId, situationId)
        saveRequests += request
        return onSaveNewLink(request)
    }

    override suspend fun checkLink(url: String): AppResult<LinkCheckResult, SaveLinkError> = onCheckLink(url)

    override suspend fun recommendLinks(
        situationId: Long,
        emotionId: Long,
        cursor: String?,
        size: Int,
    ): AppResult<RecommendationPage, DataError.Network> = onRecommendLinks(cursor)

    override suspend fun getRecentLinks(limit: Int): AppResult<List<LinkSimpleInfo>, DataError.Network> {
        recentLinksRequestCount++
        return onGetRecentLinks()
    }

    override suspend fun getLinkDetail(userLinkuId: Long): AppResult<LinkResultInfo, DataError.Network> {
        detailRequestCount++
        return onGetLinkDetail(userLinkuId)
    }

    override suspend fun updateLink(
        userLinkuId: Long,
        image: TempImageFile?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
        categoryId: Long?,
        title: String?,
    ): AppResult<LinkResultInfo, DataError.Network> {
        val request = UpdateLinkRequest(userLinkuId, image, memo, emotionId, situationId, categoryId, title)
        updateRequests += request
        return onUpdateLink(request).onSuccess { linkChanges.emit(LinkChange.Updated(userLinkuId)) }
    }

    override suspend fun deleteLink(userLinkuId: Long): EmptyResult<DataError.Network> {
        deleteRequests += userLinkuId
        return onDeleteLink(userLinkuId)
            .onSuccess { linkChanges.emit(LinkChange.Deleted(userLinkuId)) }
    }

    override fun searchLinks(searchQuery: String): Flow<PagingData<LinkuSearchInfo>> = unused()
}
