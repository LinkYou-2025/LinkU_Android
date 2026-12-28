package com.linku.file.presentation.viewmodel.state

/**
 * 파일 화면이 토스트로 알릴 일회성 이벤트입니다.
 *
 * 서버의 원문 오류나 사용자 정보는 담지 않습니다.
 */
internal sealed interface FileEvent {
    /** 나의 폴더의 폴더나 링크 요청이 실패함 */
    data object RequestFailed : FileEvent

    /** 공유폴더 나가기 요청이 실패함 */
    data object LeaveFailed : FileEvent

    /** 공유폴더에서 나갔지만 폴더 목록을 새로 불러오지 못함 */
    data object LeaveRefreshFailed : FileEvent
}
