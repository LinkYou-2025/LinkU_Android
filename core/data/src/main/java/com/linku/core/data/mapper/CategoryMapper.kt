package com.linku.core.data.mapper

import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.data.api.dto.folder.CategoryColorListResponseDTO

fun CategoryColorListResponseDTO.toDomain(): CategoryColorList =
    CategoryColorList(
        categoryId = categoryId,
        categoryName = categoryName,
        colorName = colorName,
        colorCode1 = colorCode1,
        colorCode2 = colorCode2,
        colorCode3 = colorCode3,
        colorCode4 = colorCode4
    )
