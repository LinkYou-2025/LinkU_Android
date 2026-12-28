package com.linku.core.data.implementation.repository

import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.domain.repository.CategoryRepository
import com.linku.core.data.api.CategoryApi
import com.linku.core.data.api.dto.folder.UpdateCategoryColorRequestDTO
import com.linku.core.data.mapper.toDomain
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import javax.inject.Inject

class CategoryRepositoryImpl @Inject constructor(
    private val categoryApi: CategoryApi
) : CategoryRepository {

    // 카테고리 색깔 조회
    override suspend fun getCategoryColor(): AppResult<List<CategoryColorList>, DataError.Network> =
        safeApiCall { categoryApi.getCategoryColor().requireResult().map { it.toDomain() } }

    // 카테고리(폴더) 색상 변경
    override suspend fun updateCategoryColor(
        categoryId: Long,
        body: Long
    ): EmptyResult<DataError.Network> = safeApiCall {
        categoryApi.updateCategoryColor(categoryId, UpdateCategoryColorRequestDTO(body))
            .requireSuccess()
    }
}
