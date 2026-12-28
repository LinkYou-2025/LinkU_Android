package com.linku.curation.data.api.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class KeywordDTO(
    @field:Json(name = "name")
    val name: String,
    @field:Json(name = "count")
    val count: Int,
)