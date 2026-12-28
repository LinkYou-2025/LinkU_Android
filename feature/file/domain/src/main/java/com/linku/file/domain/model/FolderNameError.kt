package com.linku.file.domain.model

import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.DataError

/** 하위 폴더를 만들거나 이름을 바꾸지 못한 이유입니다. */
sealed interface FolderNameError : AppError {

    /** 같은 상위 폴더에 이미 있는 이름 */
    data object Duplicated : FolderNameError

    /**
     * 이름과 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : FolderNameError
}
