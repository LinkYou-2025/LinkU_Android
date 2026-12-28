package com.linku.curation.domain.usecase

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.getOrElse
import com.linku.curation.domain.model.KeyWord
import com.linku.curation.domain.repository.CurationRepository
import com.linku.core.domain.repository.UserRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * 큐레이션 2번 카드 상세(#43-1) 화면에 필요한 데이터를 한 번에 조회하는 유스케이스.
 *
 * 닉네임과 같은 직업 유저들의 이번 달 키워드 목록을 병렬로 요청해
 * [KeywordModel]로 조합한다.
 *
 * @property curationRepository 키워드 목록을 조회하는 저장소.
 * @property userRepository 사용자 닉네임을 조회하는 저장소.
 */
class CurationKeywordUseCase @Inject constructor(
    private val curationRepository: CurationRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(month: String): AppResult<KeywordModel, DataError.Network> = coroutineScope {
        val userInfoDeferred = async { userRepository.getUserInfo(0L) }
        val keywordsDeferred = async { curationRepository.getJobTopKeywords(month) }

        // 하나라도 실패하면 남은 요청을 취소하고 바로 알림
        val userInfo = userInfoDeferred.await().getOrElse {
            coroutineContext.cancelChildren()
            return@coroutineScope AppResult.Failure(it)
        }
        val keywords = keywordsDeferred.await().getOrElse {
            coroutineContext.cancelChildren()
            return@coroutineScope AppResult.Failure(it)
        }

        AppResult.Success(
            KeywordModel(
                nickname = userInfo.nickname,
                jobName = userInfo.jobName,
                keywords = keywords,
            )
        )
    }
}

/**
 * 큐레이션 2번 카드 상세 화면(#43-1)에서 사용되는 데이터 모델.
 *
 * 사용자의 닉네임, 직업군 정보 및 해당 직업군에서 유행하는 키워드 목록을 포함한다.
 *
 * @property nickname 사용자의 닉네임.
 * @property jobName 사용자의 직업 이름.
 * @property keywords 해당 직업군 유저들의 이번 달 주요 키워드 리스트.
 */
data class KeywordModel(
    val nickname: String,
    val jobName: String,
    val keywords: List<KeyWord>,
)
