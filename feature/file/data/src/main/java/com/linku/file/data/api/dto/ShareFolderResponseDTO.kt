package com.linku.file.data.api.dto

import com.squareup.moshi.Json

// com.linku.file.domain.model.SharedFolderSimpleInfo -> 구조를 공유
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ShareFolderResponseDTO(

    @field:Json(name = "folderId")
    val folderId: Long,

    @field:Json(name = "userId")
    val userId: Long,

    @field:Json(name = "permission")
    val permission: String,

    @field:Json(name = "sharedAt")
    val sharedAt: String

)