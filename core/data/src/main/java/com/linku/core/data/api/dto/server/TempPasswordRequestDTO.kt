package com.linku.core.data.api.dto.server

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TempPasswordRequestDTO(
    val email: String
)