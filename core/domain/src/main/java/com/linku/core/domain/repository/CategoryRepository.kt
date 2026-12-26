package com.linku.core.domain.repository

import com.linku.core.domain.model.CategoryColorList

interface CategoryRepository {

    // 카테고리 색깔을 가져온다
    suspend fun getCategoryColor(): List<CategoryColorList>

    // 카테고리(폴더)의 색상을 변경한다
    suspend fun updateCategoryColor(
        categoryId: Long,
        body: Long
    )
}
