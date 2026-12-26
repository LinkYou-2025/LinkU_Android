package com.linku.core.domain.model

import java.io.File

data class TempImageFile(
    val file: File,
    val mimeType: String,
)