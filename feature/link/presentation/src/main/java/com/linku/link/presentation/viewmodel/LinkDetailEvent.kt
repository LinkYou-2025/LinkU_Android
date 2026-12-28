package com.linku.link.presentation.viewmodel

/** 링크 상세 화면이 한 번만 처리하는 수정과 삭제의 결과입니다. */
internal sealed interface LinkDetailEvent {

    /** 편집한 내용을 저장했습니다. */
    data object Updated : LinkDetailEvent

    /** 편집한 내용을 저장하지 못했습니다. */
    data object UpdateFailed : LinkDetailEvent

    /** 링크를 삭제했습니다. */
    data object Deleted : LinkDetailEvent

    /** 링크를 삭제하지 못했습니다. */
    data object DeleteFailed : LinkDetailEvent
}
