package com.linku.curation.domain.usecase

import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.unsupported
import com.linku.curation.domain.model.CurationDetail
import com.linku.curation.domain.model.KeyWord
import com.linku.curation.domain.model.LinkByKeyWord
import com.linku.curation.domain.model.MyLatestCuration
import com.linku.curation.domain.model.MyTopTag
import com.linku.curation.domain.model.RecommendLink
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.repository.CurationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 여러 요청을 함께 보내는 큐레이션 UseCase가 실패와 취소를 구분하는지 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class ParallelRequestTest {

    private val offline = AppResult.Failure(DataError.Network.NO_INTERNET)

    /** 먼저 기다리는 요청은 실패하고 함께 보낸 요청은 끝나지 않는 UseCase 호출 */
    private val failingCalls: Map<String, suspend (PendingRequests) -> AppResult<*, DataError.Network>> = mapOf(
        "메인" to { pending ->
            CurationMainUseCase(curationRepository(pending, sections = { offline }))()
        },
        "월간 상세" to { pending ->
            MonthlyCurationDetailedUseCase(
                curationRepository(pending, detail = { offline }),
                userRepository(pending),
            )(curationId = 1L, month = "2026-01")
        },
        "키워드" to { pending ->
            CurationKeywordUseCase(
                curationRepository(pending),
                userRepository(pending, userInfo = { offline }),
            )("2026-01")
        },
        "키워드별 링크" to { pending ->
            GetKeywordLinksUseCase(
                curationRepository(pending),
                userRepository(pending, nickname = { offline }),
            )("키워드")
        },
    )

    @Test
    fun `요청이 실패하면 끝나지 않은 나머지를 취소하고 바로 반환한다`() = runTest {
        failingCalls.forEach { (name, call) ->
            val pending = PendingRequests()
            val result = async { call(pending) }
            runCurrent()

            assertTrue("$name: 나머지를 기다리지 않아야 함", result.isCompleted)
            assertEquals(name, offline, result.await())
            assertTrue("$name: 함께 보낸 요청이 있어야 함", pending.started > 0)
            assertEquals("$name: 남은 요청을 모두 취소해야 함", pending.started, pending.cancelled)
        }
    }

    @Test
    fun `화면이 사라져 취소되면 실패로 반환하지 않는다`() = runTest {
        val pending = PendingRequests()
        val curationRepository = curationRepository(pending)
        val userRepository = userRepository(pending)
        val calls: List<suspend () -> AppResult<*, DataError.Network>> = listOf(
            { CurationMainUseCase(curationRepository)() },
            { MonthlyCurationDetailedUseCase(curationRepository, userRepository)(1L, "2026-01") },
            { CurationKeywordUseCase(curationRepository, userRepository)("2026-01") },
            { GetKeywordLinksUseCase(curationRepository, userRepository)("키워드") },
        )

        calls.forEach { call ->
            var returned = false
            val job = launch {
                call()
                returned = true
            }
            runCurrent()
            job.cancelAndJoin()

            assertFalse(returned)
        }
        assertEquals(pending.started, pending.cancelled)
    }

    @Test
    fun `닉네임을 받지 못해도 월간 상세를 보여 준다`() = runTest {
        val pending = PendingRequests()
        val useCase = MonthlyCurationDetailedUseCase(
            curationRepository(
                pending,
                detail = { AppResult.Success(CurationDetail(curationId = 1L)) },
                recommendLinks = { AppResult.Success(emptyList()) },
                topTags = { AppResult.Success(emptyList()) },
            ),
            userRepository(pending, nickname = { offline }),
        )

        val expected = MonthlyCurationDetail(
            detail = CurationDetail(curationId = 1L),
            nickname = "",
            recommendLink = emptyList(),
            topTags = emptyList(),
        )
        assertEquals(AppResult.Success(expected), useCase(curationId = 1L, month = "2026-01"))
    }

    @Test
    fun `월의 형식이 다르면 요청하지 않고 실패를 반환한다`() = runTest {
        val pending = PendingRequests()
        val useCase = MonthlyCurationDetailedUseCase(curationRepository(pending), userRepository(pending))

        listOf("", "2026", "2026-13").forEach { month ->
            assertEquals(month, AppResult.Failure(DataError.Network.UNKNOWN), useCase(1L, month))
        }
        assertEquals(0, pending.started)
    }

    /** 끝나지 않는 요청이 시작되고 취소된 횟수입니다. */
    private class PendingRequests {
        var started = 0
        var cancelled = 0

        /** 취소될 때까지 응답하지 않습니다. */
        suspend fun await(): Nothing {
            started++
            try {
                awaitCancellation()
            } catch (e: CancellationException) {
                cancelled++
                throw e
            }
        }
    }

    /** 결과를 정하지 않은 요청에는 응답하지 않는 [CurationRepository]를 만듭니다. */
    private fun curationRepository(
        pending: PendingRequests,
        sections: suspend () -> AppResult<List<SectionItem>, DataError.Network> = { pending.await() },
        detail: suspend () -> AppResult<CurationDetail, DataError.Network> = { pending.await() },
        recommendLinks: suspend () -> AppResult<List<RecommendLink>, DataError.Network> = { pending.await() },
        topTags: suspend () -> AppResult<List<MyTopTag>, DataError.Network> = { pending.await() },
    ) = object : CurationRepository by unsupported() {
        override suspend fun getSections(month: String?) = sections()
        override suspend fun getLatestCuration(): AppResult<MyLatestCuration, DataError.Network> = pending.await()
        override suspend fun getCurationDetail(curationId: Long) = detail()
        override suspend fun getRecommendLinks(curationId: Long) = recommendLinks()
        override suspend fun getMyTopTags(month: String, limit: Int) = topTags()
        override suspend fun getJobTopKeywords(month: String, limit: Int): AppResult<List<KeyWord>, DataError.Network> =
            pending.await()
        override suspend fun getLinksByKeyword(keyword: String): AppResult<List<LinkByKeyWord>, DataError.Network> =
            pending.await()
    }

    /** 결과를 정하지 않은 요청에는 응답하지 않는 [UserRepository]를 만듭니다. */
    private fun userRepository(
        pending: PendingRequests,
        userInfo: suspend () -> AppResult<UserInfo, DataError.Network> = { pending.await() },
        nickname: suspend () -> AppResult<String, DataError.Network> = { pending.await() },
    ) = object : UserRepository by unsupported() {
        override suspend fun getUserInfo(userId: Long) = userInfo()
        override suspend fun getNickname() = nickname()
    }
}
