package com.linku.core.data.implementation.repository

import com.linku.core.data.api.CategoryApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.folder.CategoryColorListResponseDTO
import com.linku.core.data.api.dto.folder.UpdateCategoryColorRequestDTO
import com.linku.core.data.api.dto.folder.UserCategoryColorResponseDTO
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.unsupported
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** [CategoryRepositoryImpl]이 색상 조회와 변경의 실패를 숨기지 않는지 검증합니다. */
class CategoryRepositoryImplTest {

    private val api = FakeCategoryApi()
    private val repository = CategoryRepositoryImpl(api)

    @Test
    fun `색상을 불러오지 못하면 빈 목록이 아니라 실패를 돌려준다`() = runTest {
        api.onGetColors = { throw IOException("offline") }

        assertEquals(AppResult.Failure(DataError.Network.NO_INTERNET), repository.getCategoryColor())
    }

    @Test
    fun `색상을 바꾸지 못하면 실패를 돌려준다`() = runTest {
        api.onUpdateColor = { throw IOException("offline") }
        assertEquals(
            AppResult.Failure(DataError.Network.NO_INTERNET),
            repository.updateCategoryColor(categoryId = 1L, body = 2L),
        )

        api.onUpdateColor = { response(isSuccess = false, code = "COMMON500") }
        assertEquals(
            AppResult.Failure(DataError.Network.SERVER_ERROR),
            repository.updateCategoryColor(categoryId = 1L, body = 2L),
        )
    }

    @Test
    fun `색상을 바꾸면 성공을 돌려준다`() = runTest {
        api.onUpdateColor = { response(isSuccess = true, code = "COMMON200") }

        assertEquals(AppResult.Success(Unit), repository.updateCategoryColor(categoryId = 1L, body = 2L))
    }

    @Test
    fun `조회를 취소하면 실패를 돌려주지 않고 끝낸다`() = runTest {
        val started = CompletableDeferred<Unit>()
        api.onGetColors = {
            started.complete(Unit)
            CompletableDeferred<Nothing>().await()
        }
        var result: AppResult<*, *>? = null

        val request = launch { result = repository.getCategoryColor() }
        started.await()
        request.cancelAndJoin()

        assertTrue(request.isCancelled)
        assertNull(result)
    }

    private class FakeCategoryApi : CategoryApi by unsupported() {
        var onGetColors: suspend () -> BaseResponse<List<CategoryColorListResponseDTO>> =
            { error("지정되지 않은 호출") }
        var onUpdateColor: suspend () -> BaseResponse<UserCategoryColorResponseDTO> =
            { error("지정되지 않은 호출") }

        override suspend fun getCategoryColor() = onGetColors()
        override suspend fun updateCategoryColor(categoryId: Long, body: UpdateCategoryColorRequestDTO) =
            onUpdateColor()
    }

    private companion object {
        /** 색상 변경 응답을 만듭니다. 저장소는 결과를 쓰지 않습니다. */
        fun response(isSuccess: Boolean, code: String) = BaseResponse(
            isSuccess = isSuccess,
            code = code,
            message = "",
            result = UserCategoryColorResponseDTO(
                categoryId = 1L,
                colorName = "",
                colorCode1 = "",
                colorCode2 = "",
                colorCode3 = "",
                colorCode4 = "",
            ),
        )
    }
}
