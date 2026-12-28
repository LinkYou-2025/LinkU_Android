package com.linku.curation.domain.usecase

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.getOrElse
import com.linku.curation.domain.model.CurationDetail
import com.linku.curation.domain.model.MyTopTag
import com.linku.curation.domain.model.RecommendLink
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.repository.CurationRepository
import com.linku.core.domain.repository.UserRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import javax.inject.Inject

/**
 * 월간 큐레이션 상세 화면에 필요한 데이터를 한 번에 조회하는 유스케이스입니다.
 *
 * 다음 데이터를 병렬로 요청하여 하나의 [MonthlyCurationDetail]로 조합합니다.
 *
 * - 월간 큐레이션 상세 정보
 * - 사용자 닉네임
 * - 추천 링크 목록
 * - 월별 상위 태그
 *
 * 각 API는 `coroutineScope`와 `async`를 사용하여 동시에 호출되며,
 * 닉네임을 뺀 요청이 모두 성공한 경우에만 [MonthlyCurationDetail]을 반환합니다.
 * 하나라도 실패하면 남은 요청을 취소하고 그 실패를 반환합니다.
 *
 * @property curationRepository 월간 큐레이션 관련 데이터를 조회하는 저장소입니다.
 * @property userRepository 사용자 정보를 조회하는 저장소입니다.
 *
 */
class MonthlyCurationDetailedUseCase @Inject constructor(
    private val curationRepository: CurationRepository,
    private val userRepository: UserRepository
) {
    /**
     * 지정한 월간 큐레이션의 상세 화면에 필요한 데이터를 조회합니다.
     *
     * @param curationId 조회할 월간 큐레이션의 식별자입니다.
     * @param month 상위 태그 조회에 사용할 월(`yyyy-MM`)입니다.
     * @return 조회 결과를 담은 [MonthlyCurationDetail]. [month]의 형식이 다르거나 요청이 실패하면 실패
     */
    suspend operator fun invoke(
        curationId: Long,
        month: String
    ): AppResult<MonthlyCurationDetail, DataError.Network> {
        // 태그 조회는 이전 달로 사용
        val previousMonth = previousMonthOf(month)
            ?: return AppResult.Failure(DataError.Network.UNKNOWN)

        return coroutineScope {
            val detailDeferred = async { curationRepository.getCurationDetail(curationId) }
            val nicknameDeferred = async { userRepository.getNickname() }
            val recommendLinksDeferred = async { curationRepository.getRecommendLinks(curationId) }
            val topTagsDeferred = async { curationRepository.getMyTopTags(previousMonth) }

            // 하나라도 실패하면 남은 요청을 취소하고 바로 알림
            val detail = detailDeferred.await().getOrElse {
                coroutineContext.cancelChildren()
                return@coroutineScope AppResult.Failure(it)
            }
            // 닉네임은 없어도 화면을 보여 줄 수 있음
            val nickname = nicknameDeferred.await().getOrElse { "" }
            val recommendLinks = recommendLinksDeferred.await().getOrElse {
                coroutineContext.cancelChildren()
                return@coroutineScope AppResult.Failure(it)
            }
            val topTags = topTagsDeferred.await().getOrElse {
                coroutineContext.cancelChildren()
                return@coroutineScope AppResult.Failure(it)
            }

            AppResult.Success(
                MonthlyCurationDetail(
                    detail = detail,
                    nickname = nickname,
                    recommendLink = recommendLinks,
                    topTags = topTags
                )
            )
        }
    }

    /**
     * 이전 달을 구합니다.
     *
     * @param month 기준 월(`yyyy-MM`). 화면 이동 인자로 받으므로 형식이 다를 수 있음
     * @return `yyyy-MM` 형식의 이전 달. [month]의 형식이 다르면 `null`
     */
    private fun previousMonthOf(month: String): String? {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM")
        return try {
            YearMonth.parse(month, formatter).minusMonths(1).format(formatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

/**
 * 월간 큐레이션의 상세 정보를 나타내는 데이터 클래스입니다.
 *
 * @property detail 큐레이션의 핵심 메타데이터 및 콘텐츠 정보입니다.
 * @property nickname 유저 닉네임이며, 조회 실패 시 빈 문자열입니다.
 * @property recommendLink 이 월간 큐레이션과 관련된 추천 링크 목록입니다.
 * @property topTags 이 월간 큐레이션의 상위 태그 목록입니다.
 */
data class MonthlyCurationDetail(
    val detail: CurationDetail,
    val nickname: String = "",
    val recommendLink: List<RecommendLink>,
    val topTags: List<MyTopTag>
)