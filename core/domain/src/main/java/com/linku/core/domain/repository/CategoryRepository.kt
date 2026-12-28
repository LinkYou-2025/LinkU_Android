package com.linku.core.domain.repository

import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult

interface CategoryRepository {

    // 카테고리 색깔을 가져온다
    suspend fun getCategoryColor(): AppResult<List<CategoryColorList>, DataError.Network>

    // 카테고리(폴더)의 색상을 변경한다
    suspend fun updateCategoryColor(
        categoryId: Long,
        body: Long
    ): EmptyResult<DataError.Network>
}
