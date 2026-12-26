package com.linku.file.data.api.dto

import com.squareup.moshi.Json

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FolderTreeResponseDTO(

    @field:Json(name = "folderId")
    val folderId: Long,

    @field:Json(name = "folderName")
    val folderName: String,

    @field:Json(name = "categoryId")
    val categoryId: Long,

    @field:Json(name = "isBookmarked")
    val isBookmarked: Boolean = false,

    @field:Json(name = "children")
    val children: List<FolderTreeResponseDTO>? = null
)
