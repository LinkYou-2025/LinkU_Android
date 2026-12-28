package com.linku.file.data.mapper

import com.linku.core.data.network.ApiFailure
import com.linku.file.domain.model.FolderNameError
import com.linku.file.domain.model.InvitationError

/** 하위 폴더 생성과 이름 변경의 실패를 바꿉니다. */
internal fun ApiFailure.toFolderNameError(): FolderNameError = when (serverCode) {
    "FOLDER_NAME409" -> FolderNameError.Duplicated
    else -> FolderNameError.Data(reason)
}

/** 초대 조회와 수락의 실패를 바꿉니다. */
internal fun ApiFailure.toInvitationError(): InvitationError = when (serverCode) {
    "FOLDER_TOKEN404",
    "FOLDER_TOKEN_INVALID404",
    "FOLDER_LINK_INVALID404",
    "FOLDER_CREATOR403",
    -> InvitationError.Invalid

    else -> InvitationError.Data(reason)
}
