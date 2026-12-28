package com.linku.core.data.implementation.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.linku.core.data.mapper.toSaveLinkError
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.model.link.LinkResultInfo
import com.linku.core.domain.model.link.LinkSimpleInfo
import com.linku.core.domain.model.link.RecommendationPage
import com.linku.core.domain.model.link.TempImageFile
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.model.link.LinkCheckResult
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.model.search.LinkuSearchInfo
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.data.api.LinkuApi
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.result.onSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

/*
* 여기는 인증이 필요한 모든 api의 시작으로 뷰모델은 토큰/인증/리프레쉬를 모르도록 설계함.
* 인증 헤더와 토큰 재발급은 @AuthClient Retrofit이 처리함.
* */

class LinkuRepositoryImpl @Inject constructor(
    private val linkuApi: LinkuApi,
): LinkuRepository {
    // 받는 화면이 처리하는 중에 연달아 바뀌어도 알림이 빠지지 않도록 버퍼를 둠
    private val _linkChanges = MutableSharedFlow<LinkChange>(extraBufferCapacity = LINK_CHANGE_BUFFER)
    override val linkChanges: Flow<LinkChange> = _linkChanges.asSharedFlow()

    // 빈 문자열(또는 공백) -> null 정리용
    private fun String?.nullIfBlank(): String? =
        if (this.isNullOrBlank()) null else this

    // 새로운 링크 저장
    override suspend fun saveNewLink(
        image: TempImageFile?,
        url: String,
        title: String?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
    ): AppResult<LinkSimpleInfo, SaveLinkError> {
        // 필수 URL 파트(서버에서 "linku" or "url"로 받는 이름 확인 필수)
        val linkuBody: RequestBody =
            url.toRequestBody("text/plain".toMediaTypeOrNull())

        // 메모: 빈 문자열이면 null 로 처리하여 @Part 자체를 생략
        val memoBody: RequestBody? =
            memo.nullIfBlank()
                ?.toRequestBody("text/plain".toMediaTypeOrNull())

        // 감정: null 이면 @Part 생략
        val emotionBody: RequestBody? =
            emotionId?.toString()
                ?.toRequestBody("text/plain".toMediaTypeOrNull())

        val titleBody: RequestBody? =
            title.nullIfBlank()
                ?.toRequestBody("text/plain".toMediaTypeOrNull())

        val situationBody: RequestBody? =
            situationId?.toString()
                ?.toRequestBody("text/plain".toMediaTypeOrNull())

        // --- API 호출 ---
        return safeApiCall(toError = { it.toSaveLinkError() }) {
            // 이미지 파트: 있을 때만 첨부
            val imagePart: MultipartBody.Part? = image?.let { tempImage ->
                MultipartBody.Part.createFormData(
                    name = "image",
                    filename = tempImage.file.name,
                    body = tempImage.file.asRequestBody(
                        tempImage.mimeType.toMediaType(),
                    ),
                )
            }

            val dto = linkuApi.addLink(
                image = imagePart,
                linku = linkuBody,
                memo = memoBody,
                emotionId = emotionBody,
                situationId = situationBody,
                title = titleBody
            ).requireResult()

            LinkSimpleInfo(
                userLinkuId = requireNotNull(dto.userLinkuId) {
                    "링크 저장 응답에 userLinkuId가 없습니다."
                },
                categoryId = dto.categoryId,
                memo = dto.memo,
                emotionId = dto.emotionId,
                title = dto.title,
                domain = dto.domain.orEmpty(),
                domainImageUrl = dto.domainImageUrl,
                linkuImageUrl = dto.linkuImageUrl,
                aiArticleExists = dto.aiArticleExists == true,
            )
        }
    }

    // 링크 유효성 검사
    override suspend fun checkLink(url: String): AppResult<LinkCheckResult, SaveLinkError> =
        safeApiCall(toError = { it.toSaveLinkError() }) {
            val isExist = requireNotNull(linkuApi.checkLink(url = url).requireResult().isExist) {
                "링크 존재 여부 응답에 isExist가 없습니다."
            }
            if (isExist) LinkCheckResult.AlreadySaved else LinkCheckResult.Available
        }

    // 링크 추천
    override suspend fun recommendLinks(
        situationId: Long,
        emotionId: Long,
        cursor: String?,
        size: Int,
    ): AppResult<RecommendationPage, DataError.Network> = safeApiCall {
        val dto = linkuApi.recommendLink(
            situationId = situationId,
            emotionId = emotionId,
            cursor = cursor,
            size = size,
        ).requireResult()

        RecommendationPage(
            items = dto.items.map { item ->
                LinkSimpleInfo(
                    userLinkuId = requireNotNull(item.userLinkuId) {
                        "링크 추천 응답에 userLinkuId가 없습니다."
                    },
                    categoryId = item.categoryId,
                    memo = item.memo,
                    emotionId = item.emotionId,
                    title = item.title,
                    domain = item.domain.orEmpty(),
                    domainImageUrl = item.domainImageUrl,
                    linkuImageUrl = item.linkuImageUrl,
                    aiArticleExists = item.aiArticleExists,
                )
            },
            nextCursor = dto.nextCursor,
            hasNext = dto.hasNext,
        )
    }

    // 최근 열람 링크 조회
    override suspend fun getRecentLinks(
        limit: Int,
    ): AppResult<List<LinkSimpleInfo>, DataError.Network> = safeApiCall {
        // 홈에서 가장 먼저 호출하는 인증 요청임.
        linkuApi.recentLinks(limit = limit).requireResult().map { dto ->
            LinkSimpleInfo(
                userLinkuId = requireNotNull(dto.userLinkuId) {
                    "최근 링크 응답에 userLinkuId가 없습니다."
                },
                categoryId = dto.categoryId,
                memo = dto.memo,
                emotionId = dto.emotionId,
                title = dto.title,
                domain = dto.domain.orEmpty(),
                domainImageUrl = dto.domainImageUrl,
                linkuImageUrl = dto.linkuImageUrl,
                aiArticleExists = dto.aiArticleExists,
            )
        }
    }

    // 링크 상세 보기 구현
    override suspend fun getLinkDetail(
        userLinkuId: Long,
    ): AppResult<LinkResultInfo, DataError.Network> = safeApiCall {
        val dto = linkuApi.viewDetailLink(userLinkuId = userLinkuId).requireResult()

        LinkResultInfo(
            userId = dto.userId,
            userLinkuId = requireNotNull(dto.userLinkuId) {
                "링크 상세 응답에 userLinkuId가 없습니다."
            },
            linkuFolderId = dto.linkuFolderId,
            categoryId = dto.categoryId,
            linku = dto.linku,
            memo = dto.memo?.takeIf { memo -> memo.isNotBlank() },
            emotionId = dto.emotionId,
            situationId = dto.situationId,
            isEmotionAi = dto.isEmotionAi,
            isSituationAi = dto.isSituationAi,
            domain = dto.domain.orEmpty(),
            title = dto.title,
            domainImageUrl = dto.domainImageUrl,
            linkuImageUrl = dto.linkuImageUrl,
            aiArticleExists = dto.aiArticleExists == true,
            keyword = dto.keyword?.takeIf { keyword -> keyword.isNotBlank() },
            summary = dto.summary?.takeIf { summary -> summary.isNotBlank() },
            createdAt = dto.createdAt,
            updatedAt = dto.updatedAt
        )
    }

    override fun searchLinks(
        searchQuery: String,
    ): Flow<PagingData<LinkuSearchInfo>> =
        Pager(
            config = PagingConfig(
                pageSize = 10,
                initialLoadSize = 10,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = {
                LinkuSearchPagingSource(
                    linkuApi = linkuApi,
                    searchQuery = searchQuery,
                )
            },
        ).flow

    /**
     * 변경된 텍스트, ID 및 이미지를 multipart part로 전달합니다.
     *
     * 서버가 모든 링크 수정 요청에 `multipart/form-data`를 요구하므로 이미지 유무와 관계없이
     * 하나의 API를 호출합니다. `null`인 값은 part에서 생략하고 빈 메모는 삭제 요청을 나타내는
     * 길이 0의 `text/plain` part로 유지합니다.
     */
    override suspend fun updateLink(
        userLinkuId: Long,
        image: TempImageFile?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
        categoryId: Long?,
        title: String?,
    ): AppResult<LinkResultInfo, DataError.Network> {
        val textPlainMediaType = "text/plain".toMediaType()
        val memoPart = memo?.toRequestBody(textPlainMediaType)
        val emotionPart = emotionId?.toString()?.toRequestBody(textPlainMediaType)
        val situationPart = situationId?.toString()?.toRequestBody(textPlainMediaType)
        val categoryPart = categoryId?.toString()?.toRequestBody(textPlainMediaType)
        val titlePart = title?.toRequestBody(textPlainMediaType)

        return safeApiCall {
            // 이미지 파트: 있을 때만 첨부
            val imagePart: MultipartBody.Part? = image?.let { tempImage ->
                MultipartBody.Part.createFormData(
                    name = "image",
                    filename = tempImage.file.name,
                    body = tempImage.file.asRequestBody(
                        tempImage.mimeType.toMediaType(),
                    ),
                )
            }

            val dto = linkuApi.updateLink(
                userLinkuId = userLinkuId,
                memo = memoPart,
                emotionId = emotionPart,
                situationId = situationPart,
                categoryId = categoryPart,
                title = titlePart,
                image = imagePart,
            ).requireResult()

            LinkResultInfo(
                userId = dto.userId,
                userLinkuId = requireNotNull(dto.userLinkuId) {
                    "링크 수정 응답에 userLinkuId가 없습니다."
                },
                linkuFolderId = dto.linkuFolderId,
                categoryId = dto.categoryId,
                linku = dto.linku,
                memo = dto.memo?.takeIf { memo -> memo.isNotBlank() },
                emotionId = dto.emotionId,
                situationId = dto.situationId,
                isEmotionAi = dto.isEmotionAi,
                isSituationAi = dto.isSituationAi,
                domain = dto.domain.orEmpty(),
                title = dto.title,
                domainImageUrl = dto.domainImageUrl,
                linkuImageUrl = dto.linkuImageUrl,
                aiArticleExists = dto.aiArticleExists == true,
                keyword = dto.keyword?.takeIf { keyword -> keyword.isNotBlank() },
                summary = dto.summary?.takeIf { summary -> summary.isNotBlank() },
                createdAt = dto.createdAt,
                updatedAt = dto.updatedAt,
            )
        }.onSuccess { _linkChanges.emit(LinkChange.Updated(userLinkuId)) }
    }

    /** 링크를 삭제하고, 성공하면 [linkChanges]로 알립니다. */
    override suspend fun deleteLink(userLinkuId: Long): EmptyResult<DataError.Network> =
        safeApiCall { linkuApi.deleteLink(userLinkuId = userLinkuId).requireSuccess() }
            .onSuccess { _linkChanges.emit(LinkChange.Deleted(userLinkuId)) }

    private companion object {
        /** 받는 쪽이 밀렸을 때 보관할 링크 변경의 수 */
        const val LINK_CHANGE_BUFFER = 64
    }
}
