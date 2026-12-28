package com.linku.curation.data.implementation.repository

import com.linku.core.data.network.requireResult
import com.linku.core.data.network.safeApiCall
import com.linku.core.data.network.safeLocalCall
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.getOrElse
import com.linku.core.domain.result.onSuccess
import com.linku.curation.domain.model.CurationDetail
import com.linku.curation.domain.model.History
import com.linku.curation.domain.model.KeyWord
import com.linku.curation.domain.model.MyLatestCuration
import com.linku.curation.domain.model.MyTopTag
import com.linku.curation.domain.model.RecommendLink
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.model.UnreadLink
import com.linku.curation.domain.repository.CurationRepository
import com.linku.curation.data.api.CurationApi
import com.linku.curation.data.mapper.CurationMapper.toDomain
import com.linku.curation.domain.model.LinkByKeyWord
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.database.CurationHistoryDao
import com.linku.core.database.CurationHistoryEntity
import com.linku.curation.data.api.dto.CurationDetailDTO
import com.linku.curation.data.api.dto.MyTopTagDTO
import com.linku.curation.data.api.dto.RecommendLinkDTO
import com.linku.core.database.ApiCacheDao
import com.linku.core.database.ApiCacheEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject


class CurationRepositoryImpl @Inject constructor(
    private val curationApi: CurationApi,
    private val historyDao: CurationHistoryDao,
    private val authPreference: AuthPreference,
    private val clock: Clock,
    private val apiCacheDao: ApiCacheDao,
    private val moshi: Moshi,
) : CurationRepository {

    override suspend fun getSections(month: String?): AppResult<List<SectionItem>, DataError.Network> =
        safeApiCall { curationApi.getSections(month).requireResult().map { it.toDomain() } }

    override suspend fun getRecommendLinks(
        curationId: Long,
    ): AppResult<List<RecommendLink>, DataError.Network> = cachedCall<List<RecommendLinkDTO>, _>(
        key = "links:$curationId",
        type = Types.newParameterizedType(List::class.java, RecommendLinkDTO::class.java),
        request = { curationApi.getRecommendLinks(curationId).requireResult() },
        toDomain = { dtos -> dtos.map { it.toDomain() } },
    )

    override suspend fun getLatestCuration(): AppResult<MyLatestCuration, DataError.Network> =
        safeApiCall { curationApi.getLatestCuration().requireResult().toDomain() }

    /**
     * 월별 큐레이션 히스토리를 조회합니다. 캐시 정책:
     *
     * - 확정된 과거 연도(받아온 시점의 올해가 그 연도보다 큰 캐시): 서버를 호출하지 않고 캐시를 반환합니다.
     * - 그 외(올해, 캐시 없음): 서버를 먼저 호출하고 성공하면 캐시를 교체합니다.
     *   서버 호출이 실패했는데 캐시가 있으면 오프라인 대비로 캐시를 반환합니다.
     *
     * 큐레이션이 생성되기 전의 빈 달이 영구 저장되지 않도록, 해가 지난 뒤에 받아온 데이터만 확정으로 봅니다.
     * 캐시를 읽거나 쓰지 못한 것은 캐시가 없는 것과 같게 다룹니다.
     *
     * @param year 조회할 연도. null이면 서버 기본값을 쓰며 캐시하지 않습니다. ex) 2025
     */
    override suspend fun getHistory(year: Int?): AppResult<List<History>, DataError.Network> {
        val userId = cacheUserId()
        if (year == null || userId == null) return fetchHistory(year)

        val prefix = "$year-"
        val cached = safeLocalCall { historyDao.getByYear(userId, prefix) }.getOrElse { emptyList() }
        if (cached.isNotEmpty() && cached.all { it.fetchedYear > year }) {
            return AppResult.Success(cached.map { it.toDomain() })
        }

        val fetched = fetchHistory(year)
        fetched.onSuccess { histories ->
            // 저장하지 못해도 조회한 결과는 그대로 보여 줌
            safeLocalCall {
                val thisYear = LocalDate.now(clock).year
                historyDao.replaceYear(userId, prefix, histories.map { it.toEntity(userId, thisYear) })
            }
        }
        if (fetched is AppResult.Failure && cached.isNotEmpty()) {
            return AppResult.Success(cached.map { it.toDomain() })
        }
        return fetched
    }

    /**
     * 서버 응답을 우선 사용하고, 성공하면 JSON으로 캐시합니다. 서버 호출이 실패했을 때만 캐시로 대체합니다.
     *
     * 온라인에서는 항상 최신 응답이 캐시를 덮어쓰므로 닉네임·문구 변경도 다음 접속에 반영됩니다.
     * 읽기 실패나 파싱 실패는 캐시 미스로 취급해 원래 서버 오류를 그대로 돌려줍니다.
     *
     * @param key 응답 종류와 파라미터. ex) "detail:98"
     * @param type 응답 DTO의 타입. JSON 변환에 사용합니다.
     * @param request 서버 호출
     * @param toDomain 받은 DTO나 캐시한 DTO를 도메인 모델로 바꾸는 동작
     */
    private suspend fun <T : Any, R : Any> cachedCall(
        key: String,
        type: java.lang.reflect.Type,
        request: suspend () -> T,
        toDomain: (T) -> R,
    ): AppResult<R, DataError.Network> {
        val userId = cacheUserId() ?: return safeApiCall { toDomain(request()) }
        val adapter = moshi.adapter<T>(type)

        // 변환할 수 없는 응답은 실패로 다루어 캐시를 덮어쓰지 않음
        val fetched = safeApiCall {
            val dto = request()
            dto to toDomain(dto)
        }

        return when (fetched) {
            is AppResult.Success -> {
                val (dto, value) = fetched.data
                // 저장하지 못해도 조회한 결과는 그대로 보여 줌
                safeLocalCall { apiCacheDao.put(ApiCacheEntity(userId, key, adapter.toJson(dto))) }
                AppResult.Success(value)
            }

            is AppResult.Failure -> {
                val cached = safeLocalCall {
                    apiCacheDao.get(userId, key)?.let { adapter.fromJson(it) }?.let(toDomain)
                }.getOrElse { null }
                if (cached != null) AppResult.Success(cached) else fetched
            }
        }
    }

    /** 캐시를 구분할 사용자 ID입니다. 로그인 정보를 읽지 못하면 `null`이며 캐시 없이 조회합니다. */
    private suspend fun cacheUserId(): Long? =
        safeLocalCall { authPreference.getUserId() }.getOrElse { null }

    private suspend fun fetchHistory(year: Int?): AppResult<List<History>, DataError.Network> =
        safeApiCall { curationApi.getHistory(year).requireResult().map { it.toDomain() } }

    private fun CurationHistoryEntity.toDomain() = History(curationId, month, thumbnailUrl)

    private fun History.toEntity(userId: Long, fetchedYear: Int) =
        CurationHistoryEntity(userId, month, curationId, thumbnailUrl, fetchedYear)

    override suspend fun getCurationDetail(
        curationId: Long,
    ): AppResult<CurationDetail, DataError.Network> = cachedCall<CurationDetailDTO, _>(
        key = "detail:$curationId",
        type = CurationDetailDTO::class.java,
        request = { curationApi.getCurationDetail(curationId).requireResult() },
        toDomain = { it.toDomain() },
    )

    override suspend fun getUnreadLink(): AppResult<List<UnreadLink>, DataError.Network> =
        safeApiCall { curationApi.getUnreadLink().requireResult().map { it.toDomain() } }

    override suspend fun getMyTopTags(
        month: String,
        limit: Int,
    ): AppResult<List<MyTopTag>, DataError.Network> = cachedCall<List<MyTopTagDTO>, _>(
        key = "tags:$month:$limit",
        type = Types.newParameterizedType(List::class.java, MyTopTagDTO::class.java),
        request = { curationApi.getMyTopTags(month, limit).requireResult() },
        toDomain = { dtos -> dtos.map { it.toDomain() } },
    )

    override suspend fun getJobTopKeywords(
        month: String,
        limit: Int,
    ): AppResult<List<KeyWord>, DataError.Network> =
        safeApiCall { curationApi.getJobTopKeywords(month, limit).requireResult().map { it.toDomain() } }

    override suspend fun getLinksByKeyword(
        keyword: String,
    ): AppResult<List<LinkByKeyWord>, DataError.Network> =
        safeApiCall { curationApi.getLinksByKeyword(keyword).requireResult().map { it.toDomain() } }
}
