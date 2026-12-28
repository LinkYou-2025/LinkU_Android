package com.linku.home.presentation

/** 홈 화면이 한 번만 처리하는 이벤트입니다. */
internal sealed interface HomeEvent {

    /** 링크를 삭제했습니다. */
    data object LinkDeleted : HomeEvent

    /** 링크를 삭제하지 못했습니다. */
    data object LinkDeleteFailed : HomeEvent
}
