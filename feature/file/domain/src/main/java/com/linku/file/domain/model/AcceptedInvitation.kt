package com.linku.file.domain.model

/**
 * 수락한 공유폴더 초대입니다.
 *
 * @property folderId 수락한 공유폴더의 ID
 * @property sharedFolders 수락한 뒤 새로 조회한 공유폴더 목록. 수락은 했지만 목록을 불러오지 못했으면 `null`
 */
data class AcceptedInvitation(
    val folderId: Long,
    val sharedFolders: List<SharedFolderInfo>?,
)
