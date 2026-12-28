package com.linku.core.domain.repository

import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult

/** 호출을 기록하고 테스트가 정한 결과를 돌려주는 [CategoryRepository]입니다. */
class FakeCategoryRepository : CategoryRepository {
    /** `함수명:인자` 형태로 기록한 호출 목록입니다. */
    val calls = mutableListOf<String>()

    var onGetCategoryColor: suspend () -> AppResult<List<CategoryColorList>, DataError.Network> =
        { AppResult.Success(emptyList()) }
    var onUpdateCategoryColor: suspend (categoryId: Long, colorId: Long) -> EmptyResult<DataError.Network> =
        { _, _ -> AppResult.Success(Unit) }

    override suspend fun getCategoryColor(): AppResult<List<CategoryColorList>, DataError.Network> {
        calls += "getCategoryColor"
        return onGetCategoryColor()
    }

    override suspend fun updateCategoryColor(
        categoryId: Long,
        body: Long,
    ): EmptyResult<DataError.Network> {
        calls += "updateCategoryColor:$categoryId,$body"
        return onUpdateCategoryColor(categoryId, body)
    }
}
