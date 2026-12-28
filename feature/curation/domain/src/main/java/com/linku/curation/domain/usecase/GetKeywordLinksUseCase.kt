package com.linku.curation.domain.usecase

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.getOrElse
import com.linku.curation.domain.model.LinkByKeyWord
import com.linku.curation.domain.repository.CurationRepository
import com.linku.core.domain.repository.UserRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * 키워드에 해당하는 링크 목록과 사용자 닉네임을 병렬로 조회하는 유스케이스.
 *
 * @property curationRepository 키워드 링크 목록을 조회하는 저장소.
 * @property userRepository 사용자 닉네임을 조회하는 저장소.
 */
class GetKeywordLinksUseCase @Inject constructor(
    private val curationRepository: CurationRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(
        keyword: String,
    ): AppResult<KeywordLinksModel, DataError.Network> = coroutineScope {
        val nicknameDeferred = async { userRepository.getNickname() }
        val linksDeferred = async { curationRepository.getLinksByKeyword(keyword) }

        // 하나라도 실패하면 남은 요청을 취소하고 바로 알림
        val nickname = nicknameDeferred.await().getOrElse {
            coroutineContext.cancelChildren()
            return@coroutineScope AppResult.Failure(it)
        }
        val links = linksDeferred.await().getOrElse {
            coroutineContext.cancelChildren()
            return@coroutineScope AppResult.Failure(it)
        }

        AppResult.Success(KeywordLinksModel(nickname = nickname, links = links))
    }
}

data class KeywordLinksModel(
    val nickname: String,
    val links: List<LinkByKeyWord>,
)
