package com.linku.file.domain.model

data class FolderPermissionInfo(
    val userId: Long,
    val userName: String,
    val permission: FolderPermission
)
