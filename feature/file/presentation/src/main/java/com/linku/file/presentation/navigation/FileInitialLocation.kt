package com.linku.file.presentation.navigation

/**
 * 초대를 수락한 뒤 파일 화면이 처음 열 위치입니다.
 *
 * 닉네임과 폴더 이름이 들어 있으므로 로그에 남기지 않습니다.
 */
sealed interface FileInitialLocation {

    /** 공유폴더 그룹. 수락한 폴더를 목록에서 찾지 못했을 때 엶 */
    data object SharedFolderGroups : FileInitialLocation

    /**
     * 공유받은 폴더의 링크 목록
     *
     * @property ownerUserId 폴더를 공유한 사용자 ID
     * @property ownerNickname 폴더를 공유한 사용자의 닉네임
     * @property folderId 공유받은 폴더 ID
     * @property folderName 공유받은 폴더 이름
     */
    data class SharedFolder(
        val ownerUserId: Long,
        val ownerNickname: String,
        val folderId: Long,
        val folderName: String,
    ) : FileInitialLocation
}
