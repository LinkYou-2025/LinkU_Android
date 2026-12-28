package com.linku.core.domain.model.auth

data class TokenReissueResult(
    val accessToken: String,
    val refreshToken: String
)