package com.linku.core.data.implementation.repository

import com.linku.core.domain.model.CategoryColorList
import com.linku.core.domain.repository.CategoryRepository
import com.linku.core.data.api.CategoryApi
import com.linku.core.data.api.dto.folder.UpdateCategoryColorRequestDTO
import com.linku.core.data.api.safeApiCall
import com.linku.core.data.api.safeApiCallUnit
import com.linku.core.data.mapper.toDomain
import javax.inject.Inject
import timber.log.Timber

class CategoryRepositoryImpl @Inject constructor(
    private val categoryApi: CategoryApi
) : CategoryRepository {

    // 카테고리 색깔 조회
    override suspend fun getCategoryColor(
    ): List<CategoryColorList> {
        Timber.tag("CategoryRepositoryImpl").d("getCategoryList")

        var categoryColorList: List<CategoryColorList> = emptyList()

        try {
            Timber.tag("CategoryRepositoryImpl").d("try")

            safeApiCall(
                apiCall = { categoryApi.getCategoryColor() }
            ).onSuccess { dtoList ->
                categoryColorList = dtoList.map { it.toDomain() }
                Timber.tag("CategoryRepositoryImpl").d("try result: $categoryColorList")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("CategoryRepositoryImpl").d(e, "error")
            return emptyList()
        }

        Timber.tag("CategoryRepositoryImpl").d("categoryList: $categoryColorList")

        return categoryColorList
    }

    // 카테고리(폴더) 색상 변경
    override suspend fun updateCategoryColor(
        categoryId: Long,
        body: Long
    ) {
        Timber.tag("CategoryRepositoryImpl").d("updateCategoryColor")

        try {
            Timber.tag("CategoryRepositoryImpl").d("try")

            val result = safeApiCallUnit {
                categoryApi.updateCategoryColor(categoryId, UpdateCategoryColorRequestDTO(body))
            }

            Timber.tag("CategoryRepositoryImpl").d("try well done: $result")
        } catch (e: Exception) {
            Timber.tag("CategoryRepositoryImpl").d(e, "error")
        }

        Timber.tag("CategoryRepositoryImpl").d("updateCategoryColor return")
    }
}
