package com.linku.file.data.api.dto

import com.squareup.moshi.Json

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FolderPermissionRequestDTO(

    @field:Json(name = "permission")
    val permission: String

)
