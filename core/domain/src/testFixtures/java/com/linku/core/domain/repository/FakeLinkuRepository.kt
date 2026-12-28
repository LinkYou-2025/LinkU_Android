package com.linku.core.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.model.LinkResultInfo
import com.linku.core.domain.model.LinkSimpleInfo
import com.linku.core.domain.model.RecommendationPage
import com.linku.core.domain.model.TempImageFile
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.model.link.LinkCheckResult
import com.linku.core.domain.model.search.LinkuSearchInfo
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

    var onSaveNewLink: suspend (SaveLinkRequest) -> LinkSimpleInfo = { unused() }
    var onCheckLink: suspend (url: String) -> LinkCheckResult = { LinkCheckResult.Available }
    var onRecommendLinks: suspend (cursor: String?) -> RecommendationPage = { unused() }
    var onGetRecentLinks: suspend () -> List<LinkSimpleInfo> = { unused() }
    var onGetLinkDetail: suspend (userLinkuId: Long) -> LinkResultInfo = { unused() }
    var onUpdateLink: suspend (UpdateLinkRequest) -> LinkResultInfo = { unused() }
    var onDeleteLink: suspend (userLinkuId: Long) -> Unit = {}

    override suspend fun saveNewLink(
        image: TempImageFile?,
        url: String,
        title: String?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
    ): LinkSimpleInfo {
        val request = SaveLinkRequest(image, url, title, memo, emotionId, situationId)
        saveRequests += request
        return onSaveNewLink(request)
    }

    override suspend fun checkLink(url: String): LinkCheckResult = onCheckLink(url)

    override suspend fun recommendLinks(
        situationId: Long,
        emotionId: Long,
        cursor: String?,
        size: Int,
    ): RecommendationPage = onRecommendLinks(cursor)

    override suspend fun getRecentLinks(limit: Int): List<LinkSimpleInfo> {
        recentLinksRequestCount++
        return onGetRecentLinks()
    }

    override suspend fun getLinkDetail(userLinkuId: Long): LinkResultInfo {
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
    ): LinkResultInfo {
        val request = UpdateLinkRequest(userLinkuId, image, memo, emotionId, situationId, categoryId, title)
        updateRequests += request
        return onUpdateLink(request).also { linkChanges.emit(LinkChange.Updated(userLinkuId)) }
    }

    override suspend fun deleteLink(userLinkuId: Long) {
        deleteRequests += userLinkuId
        onDeleteLink(userLinkuId)
        linkChanges.emit(LinkChange.Deleted(userLinkuId))
    }

    override fun searchLinks(searchQuery: String): Flow<PagingData<LinkuSearchInfo>> = unused()
}
