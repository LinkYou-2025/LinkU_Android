package com.linku.file.presentation.deeplink

import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationResult
import com.linku.file.presentation.navigation.FileInitialLocation

/**
 * 수락된 공유 폴더 결과에서 파일 화면이 처음 열 위치를 찾습니다.
 *
 * 공유받은 사용자 그룹별 폴더 트리를 순회해 서버가 초대 수락 응답으로 반환한 폴더 ID와 일치하는
 * 폴더를 찾고, 해당 그룹의 소유자 정보와 폴더 정보를 하나의 위치로 결합합니다.
 *
 * @receiver 초대 수락과 공유받은 폴더 목록 갱신이 모두 성공한 결과
 * @return 수락된 폴더의 위치. 갱신한 목록에 폴더가 아직 없으면 직접 찾을 수 있도록 공유폴더 그룹
 */
internal fun AcceptSharedFolderInvitationResult.Accepted.toFileInitialLocation(): FileInitialLocation {
    val ownerAndFolder = sharedFolders.firstNotNullOfOrNull { owner ->
        owner.findFolder(folderId)?.let { folder -> owner to folder }
    } ?: return FileInitialLocation.SharedFolderGroups
    val (owner, folder) = ownerAndFolder

    return FileInitialLocation.SharedFolder(
        ownerUserId = owner.userId,
        ownerNickname = owner.nickname,
        folderId = folder.folderId,
        folderName = folder.folderName,
    )
}

/**
 * 사용자 그룹의 전체 공유 폴더 트리에서 식별자가 일치하는 폴더를 찾습니다.
 *
 * @receiver 검색할 공유 폴더 사용자 그룹
 * @param folderId 찾을 폴더 식별자
 * @return 일치하는 폴더 또는 존재하지 않으면 `null`
 */
private fun SharedFolderInfo.findFolder(folderId: Long): FolderSimpleInfo? =
    folders.firstNotNullOfOrNull { folder -> folder.findFolder(folderId) }

/**
 * 현재 폴더와 모든 하위 폴더를 깊이 우선으로 순회하여 식별자가 일치하는 폴더를 찾습니다.
 *
 * @receiver 검색을 시작할 폴더
 * @param folderId 찾을 폴더 식별자
 * @return 일치하는 폴더 또는 현재 트리에 존재하지 않으면 `null`
 */
private fun FolderSimpleInfo.findFolder(folderId: Long): FolderSimpleInfo? {
    if (this.folderId == folderId) return this
    return children.firstNotNullOfOrNull { child -> child.findFolder(folderId) }
}
