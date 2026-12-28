package com.linku.curation.domain.usecase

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
import com.linku.curation.domain.repository.CurationRepository
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.core.domain.usecase.unused
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [GetCurationStartYearUseCase]가 큐레이션 연도 선택의 시작 연도를 올바르게 정하는지 검증합니다.
 *
 * 핵심 규칙: 저장된 가입 연도가 있으면 그 값(범위 보정)을 쓰고,
 * 없으면 연도별 조회로 큐레이션이 처음 있는 해를 찾는다.
 */
class GetCurationStartYearUseCaseTest {

    private val preference = FakeAuthPreference()

    private fun useCase(historyByYear: Map<Int, AppResult<List<History>, DataError.Network>> = emptyMap()) =
        GetCurationStartYearUseCase(FakeCurationRepository(historyByYear), preference)

    @Test
    fun `저장된 가입 연도가 있으면 서버를 조회하지 않고 그 값을 반환한다`() = runTest {
        preference.savedJoinedYear = 2026
        val repository = FakeCurationRepository(emptyMap())

        val result = GetCurationStartYearUseCase(repository, preference)(CURRENT_YEAR)

        assertEquals(2026, result)
        assertEquals(0, repository.requestedYears.size)
        assertEquals(emptyList<Int>(), preference.joinedYearSaves) // 이미 저장돼 있으니 다시 저장하지 않음
    }

    @Test
    fun `저장된 가입 연도가 최소 연도보다 작으면 최소 연도로 보정한다`() = runTest {
        preference.savedJoinedYear = 2020

        val result = useCase()(CURRENT_YEAR)

        assertEquals(2025, result)
    }

    @Test
    fun `저장된 가입 연도가 올해보다 크면 올해로 보정한다`() = runTest {
        preference.savedJoinedYear = 2030

        val result = useCase()(CURRENT_YEAR)

        assertEquals(CURRENT_YEAR, result)
    }

    @Test
    fun `저장된 값이 없고 최소 연도에 큐레이션이 있으면 최소 연도를 반환하고 저장한다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to AppResult.Success(historyWith(curationId = 10L)),
                2026 to AppResult.Success(historyWith(curationId = 20L)),
            ),
        )(CURRENT_YEAR)

        assertEquals(2025, result)
        assertEquals(listOf(2025), preference.joinedYearSaves)
    }

    @Test
    fun `앞 연도가 모두 성공했고 큐레이션이 비어 있으면 큐레이션이 있는 첫 해를 반환하고 저장한다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to AppResult.Success(emptyHistory()),
                2026 to AppResult.Success(historyWith(curationId = 20L)),
            ),
        )(CURRENT_YEAR)

        assertEquals(2026, result)
        assertEquals(listOf(2026), preference.joinedYearSaves)
    }

    @Test
    fun `앞 연도 조회가 실패하면 다음 해를 반환하지만 추정이 불확실해 저장하지 않는다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to offline,
                2026 to AppResult.Success(historyWith(curationId = 20L)),
            ),
        )(CURRENT_YEAR)

        assertEquals(2026, result)
        assertEquals(emptyList<Int>(), preference.joinedYearSaves)
    }

    @Test
    fun `찾은 해보다 뒤의 연도 조회가 실패해도 앞이 모두 확실하면 저장한다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to AppResult.Success(historyWith(curationId = 10L)),
                2026 to offline,
            ),
        )(CURRENT_YEAR)

        assertEquals(2025, result)
        assertEquals(listOf(2025), preference.joinedYearSaves)
    }

    @Test
    fun `중간 연도 조회가 실패하면 그 뒤에서 찾아도 저장하지 않는다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to AppResult.Success(emptyHistory()),
                2026 to offline,
                2027 to AppResult.Success(historyWith(curationId = 30L)),
            ),
        )(2027)

        assertEquals(2027, result)
        assertEquals(emptyList<Int>(), preference.joinedYearSaves)
    }

    @Test
    fun `저장된 값이 없고 모든 연도 조회가 실패하면 올해를 반환하고 저장하지 않는다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to offline,
                2026 to offline,
            ),
        )(CURRENT_YEAR)

        assertEquals(CURRENT_YEAR, result)
        assertEquals(emptyList<Int>(), preference.joinedYearSaves)
    }

    @Test
    fun `저장된 값이 없고 어느 해에도 큐레이션이 없으면 올해를 반환하고 저장하지 않는다`() = runTest {
        val result = useCase(
            mapOf(
                2025 to AppResult.Success(emptyHistory()),
                2026 to AppResult.Success(emptyHistory()),
            ),
        )(CURRENT_YEAR)

        assertEquals(CURRENT_YEAR, result)
        assertEquals(emptyList<Int>(), preference.joinedYearSaves)
    }

    /** 서버는 큐레이션이 없는 해에도 12개월 목록을 주되 curationId만 null로 둡니다. */
    private fun emptyHistory(): List<History> =
        (1..12).map { month -> History(curationId = null, month = "2025-%02d".format(month), thumbnailUrl = null) }

    /** 1월에만 큐레이션이 있는 해의 목록을 만듭니다. */
    private fun historyWith(curationId: Long): List<History> =
        emptyHistory().mapIndexed { index, history ->
            if (index == 0) history.copy(curationId = curationId) else history
        }

    /**
     * 연도별로 미리 정한 히스토리 결과를 돌려주고, 요청된 연도를 기록하는 테스트용 [CurationRepository]입니다.
     *
     * @property historyByYear 연도별 응답. 목록에 없는 연도는 빈 성공 응답을 돌려줍니다.
     */
    private class FakeCurationRepository(
        private val historyByYear: Map<Int, AppResult<List<History>, DataError.Network>>,
    ) : CurationRepository {
        val requestedYears = mutableListOf<Int?>()

        override suspend fun getHistory(year: Int?): AppResult<List<History>, DataError.Network> {
            requestedYears += year
            return historyByYear[year] ?: AppResult.Success(emptyList())
        }

        override suspend fun getSections(month: String?): AppResult<List<SectionItem>, DataError.Network> = unused()
        override suspend fun getRecommendLinks(curationId: Long): AppResult<List<RecommendLink>, DataError.Network> = unused()
        override suspend fun getLatestCuration(): AppResult<MyLatestCuration, DataError.Network> = unused()
        override suspend fun getCurationDetail(curationId: Long): AppResult<CurationDetail, DataError.Network> = unused()
        override suspend fun getUnreadLink(): AppResult<List<UnreadLink>, DataError.Network> = unused()
        override suspend fun getMyTopTags(month: String, limit: Int): AppResult<List<MyTopTag>, DataError.Network> = unused()
        override suspend fun getJobTopKeywords(month: String, limit: Int): AppResult<List<KeyWord>, DataError.Network> = unused()
        override suspend fun getLinksByKeyword(keyword: String): AppResult<List<LinkByKeyWord>, DataError.Network> = unused()
    }

    private companion object {
        val offline = AppResult.Failure(DataError.Network.NO_INTERNET)
        const val CURRENT_YEAR = 2026
    }
}
