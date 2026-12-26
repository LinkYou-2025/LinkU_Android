package com.linku.core.data.api

import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.folder.CategoryColorListResponseDTO
import com.linku.core.data.api.dto.folder.UpdateCategoryColorRequestDTO
import com.linku.core.data.api.dto.folder.UserCategoryColorResponseDTO
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface CategoryApi {
    // 카테고리 색상 목록 조회
    @GET("categories")
    suspend fun getCategoryColor(): BaseResponse<List<CategoryColorListResponseDTO>>

    // (중분류) 폴더 색 수정
    @PUT("categories/{categoryId}/color")
    suspend fun updateCategoryColor(
        @Path("categoryId") categoryId: Long,
        @Body body: UpdateCategoryColorRequestDTO
    ): BaseResponse<UserCategoryColorResponseDTO>
}