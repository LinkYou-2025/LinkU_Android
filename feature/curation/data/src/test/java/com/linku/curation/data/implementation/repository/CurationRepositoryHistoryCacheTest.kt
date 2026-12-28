package com.linku.curation.data.implementation.repository

import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.getOrElse
import com.linku.core.domain.testing.unsupported
import com.linku.curation.data.api.CurationApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.curation.data.api.dto.HistoryDTO
import com.linku.curation.data.api.dto.CurationDetailDTO
import com.linku.core.database.ApiCacheDao
import com.linku.core.database.ApiCacheEntity
import com.linku.core.database.CurationHistoryDao
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.linku.core.database.CurationHistoryEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.io.IOException

/**
 * [CurationRepositoryImpl.getHistory]의 캐시 정책을 검증합니다.
 *
 * 핵심 규칙: 확정된 과거 연도는 서버를 호출하지 않고, 올해는 서버를 먼저 호출하며,
 * 서버가 실패하면 캐시로 대체한다.
 */
class CurationRepositoryHistoryCacheTest {

    private val offline = AppResult.Failure(DataError.Network.NO_INTERNET)
    private val dao = FakeDao()
    private var apiCalls = 0
    private var apiResult: () -> List<HistoryDTO> = { throw IOException("offline") }
    private var detailResult: () -> CurationDetailDTO = { throw IOException("offline") }
    private val apiCacheDao = FakeApiCacheDao()
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    private val api = object : CurationApi by unsupported() {
        override suspend fun getHistory(year: Int?): BaseResponse<List<HistoryDTO>> {
            apiCalls++
            return BaseResponse(true, "OK", "ok", apiResult())
        }

        override suspend fun getCurationDetail(curationId: Long): BaseResponse<CurationDetailDTO> {
            apiCalls++
            return BaseResponse(true, "OK", "ok", detailResult())
        }
    }

    private fun auth(userId: Long?) = object : AuthPreference by unsupported() {
        override suspend fun getUserId(): Long? = userId
    }

    // 2026-06-01로 고정: "올해"는 2026
    private val clock = Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)

    private fun repo(userId: Long? = 1L) = CurationRepositoryImpl(api, dao, auth(userId), clock, apiCacheDao, moshi)

    private fun dtos(year: Int, curationId: Long? = null) =
        (1..12).map { HistoryDTO(if (it == 1) curationId else null, "%d-%02d".format(year, it), null) }

    @Test
    fun `확정된 과거 연도 캐시가 있으면 서버를 호출하지 않는다`() = runTest {
        apiResult = { dtos(2025, 10L) }
        val repository = repo()
        repository.getHistory(2025) // 1회차: 서버 호출 + 저장 (fetchedYear=2026 > 2025)

        val result = repository.getHistory(2025)

        assertEquals(1, apiCalls)
        assertEquals(10L, result.requireData().first().curationId)
    }

    @Test
    fun `올해 데이터는 캐시가 있어도 서버를 다시 호출한다`() = runTest {
        apiResult = { dtos(2026, 20L) }
        val repository = repo()
        repository.getHistory(2026)
        repository.getHistory(2026)

        assertEquals(2, apiCalls)
    }

    @Test
    fun `올해에 받은 연도는 확정으로 보지 않고 같은 해에는 다시 조회한다`() = runTest {
        // fetchedYear == 연도 → 아직 확정 아님
        dao.insertAll(listOf(CurationHistoryEntity(1L, "2026-01", null, null, fetchedYear = 2026)))
        apiResult = { dtos(2026, 5L) }

        val result = repo().getHistory(2026)

        assertEquals(1, apiCalls)
        assertEquals(5L, result.requireData().first().curationId)
    }

    @Test
    fun `서버가 실패하면 캐시가 있을 때 캐시를 성공으로 반환한다`() = runTest {
        dao.insertAll(listOf(CurationHistoryEntity(1L, "2026-01", 7L, null, fetchedYear = 2026)))

        val result = repo().getHistory(2026)

        assertEquals(7L, result.requireData().first().curationId)
    }

    @Test
    fun `서버가 실패하고 캐시도 없으면 실패를 반환한다`() = runTest {
        assertEquals(offline, repo().getHistory(2026))
    }

    @Test
    fun `실패한 응답은 캐시에 저장하지 않는다`() = runTest {
        repo().getHistory(2025)

        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun `다른 사용자의 캐시는 사용하지 않는다`() = runTest {
        apiResult = { dtos(2025, 10L) }
        repo(userId = 1L).getHistory(2025)

        repo(userId = 2L).getHistory(2025)

        assertEquals(2, apiCalls)
    }

    @Test
    fun `연도가 null이면 캐시하지 않고 서버만 호출한다`() = runTest {
        apiResult = { dtos(2026, 1L) }

        repo().getHistory(null)

        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun `상세는 서버 성공 시 캐시에 저장하고 이후 서버가 실패하면 캐시를 반환한다`() = runTest {
        detailResult = { CurationDetailDTO(98L, "2025-09", "헤더", "푸터") }
        val repository = repo()
        repository.getCurationDetail(98L)

        detailResult = { throw IOException("offline") }
        val result = repository.getCurationDetail(98L)

        assertEquals("헤더", result.requireData().headerMent)
    }

    @Test
    fun `상세는 온라인이면 서버 응답이 캐시를 덮어쓴다`() = runTest {
        val repository = repo()
        detailResult = { CurationDetailDTO(98L, "2025-09", "옛 문구", "푸터") }
        repository.getCurationDetail(98L)
        detailResult = { CurationDetailDTO(98L, "2025-09", "새 문구", "푸터") }
        repository.getCurationDetail(98L)

        detailResult = { throw IOException("offline") }
        assertEquals("새 문구", repository.getCurationDetail(98L).requireData().headerMent)
    }

    @Test
    fun `상세 캐시는 다른 사용자에게 보이지 않는다`() = runTest {
        detailResult = { CurationDetailDTO(98L, "2025-09", "헤더", "푸터") }
        repo(userId = 1L).getCurationDetail(98L)

        detailResult = { throw IOException("offline") }
        assertEquals(offline, repo(userId = 2L).getCurationDetail(98L))
    }

    // ===== 캐시를 쓸 수 없는 경우 =====

    @Test
    fun `캐시를 읽거나 쓰지 못해도 서버에서 받은 결과를 반환한다`() = runTest {
        dao.failure = IllegalStateException("db")
        apiCacheDao.failure = IllegalStateException("db")
        apiResult = { dtos(2025, 10L) }
        detailResult = { CurationDetailDTO(98L, "2025-09", "헤더", "푸터") }

        assertEquals(10L, repo().getHistory(2025).requireData().first().curationId)
        assertEquals("헤더", repo().getCurationDetail(98L).requireData().headerMent)
    }

    @Test
    fun `서버와 캐시가 모두 실패하면 서버의 실패를 반환한다`() = runTest {
        dao.failure = IllegalStateException("db")
        apiCacheDao.failure = IllegalStateException("db")

        assertEquals(offline, repo().getHistory(2025))
        assertEquals(offline, repo().getCurationDetail(98L))
    }

    @Test
    fun `캐시를 해석하지 못하면 서버의 실패를 반환한다`() = runTest {
        apiCacheDao.map[1L to "detail:98"] = "잘못된 JSON"

        assertEquals(offline, repo().getCurationDetail(98L))
    }

    @Test
    fun `로그인 정보를 읽지 못하면 캐시 없이 조회한다`() = runTest {
        apiResult = { dtos(2025, 10L) }
        val repository = CurationRepositoryImpl(
            api, dao, FailingAuthPreference, clock, apiCacheDao, moshi,
        )

        assertEquals(10L, repository.getHistory(2025).requireData().first().curationId)
        assertTrue(dao.rows.isEmpty())
    }

    /** 성공한 결과의 값을 꺼냅니다. 실패했으면 테스트도 실패합니다. */
    private fun <T> AppResult<T, DataError.Network>.requireData(): T =
        getOrElse { error("성공해야 하는데 실패함: $it") }

    /** 로그인 정보를 읽지 못하는 [AuthPreference]입니다. */
    private object FailingAuthPreference : AuthPreference by unsupported() {
        override suspend fun getUserId(): Long? = throw IOException("datastore")
    }

    /** Room 없이 메모리에서 동작하는 테스트용 범용 캐시 DAO입니다. */
    private class FakeApiCacheDao : ApiCacheDao {
        /** 읽거나 쓸 때 던질 예외. `null`이면 정상 동작 */
        var failure: Exception? = null
        val map = mutableMapOf<Pair<Long, String>, String>()
        override suspend fun get(userId: Long, key: String): String? {
            failure?.let { throw it }
            return map[userId to key]
        }

        override suspend fun put(entity: ApiCacheEntity) {
            failure?.let { throw it }
            map[entity.userId to entity.key] = entity.json
        }

        override suspend fun clearAll() = map.clear()
    }

    /** Room 없이 메모리에서 동작하는 테스트용 DAO입니다. */
    private class FakeDao : CurationHistoryDao {
        /** 읽거나 쓸 때 던질 예외. `null`이면 정상 동작 */
        var failure: Exception? = null
        val rows = mutableListOf<CurationHistoryEntity>()

        override suspend fun getByYear(userId: Long, yearPrefix: String): List<CurationHistoryEntity> {
            failure?.let { throw it }
            return rows.filter { it.userId == userId && it.month.startsWith(yearPrefix) }.sortedBy { it.month }
        }

        override suspend fun insertAll(rows: List<CurationHistoryEntity>) {
            failure?.let { throw it }
            rows.forEach { new -> this.rows.removeAll { it.userId == new.userId && it.month == new.month } }
            this.rows += rows
        }

        override suspend fun deleteByYear(userId: Long, yearPrefix: String) {
            rows.removeAll { it.userId == userId && it.month.startsWith(yearPrefix) }
        }

        override suspend fun clearAll() = rows.clear()
    }
}
