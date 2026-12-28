package com.linku.core.domain.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** [AppResult]의 확장 함수가 성공과 실패를 나누어 처리하는지 검증합니다. */
class AppResultTest {

    private val success: AppResult<Int, DataError.Network> = AppResult.Success(1)
    private val failure: AppResult<Int, DataError.Network> = AppResult.Failure(DataError.Network.TIMEOUT)

    @Test
    fun `map은 성공한 값만 바꾼다`() {
        assertEquals(AppResult.Success("값 1"), success.map { "값 $it" })
        assertEquals(failure, failure.map { error("실패에서는 실행하지 않아야 합니다.") })
    }

    @Test
    fun `mapError는 실패의 종류만 바꾼다`() {
        assertEquals(success, success.mapError<_, _, DataError.Local> { error("성공에서는 실행하지 않아야 합니다.") })
        assertEquals(
            AppResult.Failure(DataError.Local.UNKNOWN),
            failure.mapError { DataError.Local.UNKNOWN },
        )
    }

    @Test
    fun `onSuccess는 성공했을 때만 값을 받아 실행하고 원래 결과를 돌려준다`() {
        val received = mutableListOf<Int>()

        assertSame(success, success.onSuccess { received += it })
        assertSame(failure, failure.onSuccess { received += it })

        assertEquals(listOf(1), received)
    }

    @Test
    fun `onFailure는 실패했을 때만 오류를 받아 실행하고 원래 결과를 돌려준다`() {
        val received = mutableListOf<DataError.Network>()

        assertSame(success, success.onFailure { received += it })
        assertSame(failure, failure.onFailure { received += it })

        assertEquals(listOf(DataError.Network.TIMEOUT), received)
    }

    @Test
    fun `getOrElse는 성공한 값이나 실패했을 때 정한 값을 돌려준다`() {
        assertEquals(1, success.getOrElse { error("성공에서는 실행하지 않아야 합니다.") })
        assertEquals(-1, failure.getOrElse { -1 })
    }

    @Test
    fun `getOrElse에서 바로 반환하면 뒤의 요청을 실행하지 않는다`() {
        var secondRequested = false

        fun requestInOrder(): AppResult<Int, DataError.Network> {
            val first = failure.getOrElse { return AppResult.Failure(it) }
            secondRequested = true
            return AppResult.Success(first)
        }

        assertEquals(failure, requestInOrder())
        assertTrue(!secondRequested)
    }
}
