package com.linku.core.navigation

/**
 * 기능 모듈이 다른 모듈의 화면으로 이동할 때 사용하는 계약입니다.
 *
 * 기능 모듈은 이동할 화면의 라우트나 구현을 알 필요 없이 이 인터페이스만 호출하고, 실제 이동은 앱
 * 모듈이 구현합니다. 기능 모듈 내부에서만 쓰는 이동은 각 모듈이 자체 내비게이션으로 처리하며 여기에
 * 넣지 않습니다.
 */
interface AppNavigator {

    /**
     * 링크 상세 화면으로 이동합니다.
     *
     * @param userLinkuId 이동할 사용자 링크 ID
     */
    fun navigateToLinkDetail(userLinkuId: Long)

    /** 빈 링크 저장 화면으로 이동합니다. 이동은 다음 컴포지션에서 수행됩니다. */
    fun navigateToSaveLink()

    /**
     * URL을 채운 링크 저장 화면으로 이동합니다.
     *
     * 이미 저장 화면이 열려 있으면 백 스택을 중복으로 쌓지 않고 새 URL로 폼을 교체합니다. 열려 있는 화면이
     * 마지막으로 받은 URL과 같으면 작성하던 내용을 유지합니다.
     *
     * @param url 저장 폼에 채울 HTTP 또는 HTTPS URL
     */
    fun navigateToSaveLinkWithUrl(url: String)

    /**
     * 공유 폴더 링크의 읽기 전용 상세 화면으로 이동합니다.
     *
     * 다른 사용자가 저장한 링크는 상세를 조회할 수 없으므로 목록에서 받은 값을 그대로 넘깁니다.
     *
     * @param title 링크 제목
     * @param url 원본 링크 URL
     * @param imageUrl 대표 이미지 URL. 이미지가 없으면 `null`
     * @param tags 링크의 태그 목록. 태그가 없으면 빈 리스트
     * @param categoryId 카테고리 ID. 카테고리가 없으면 `null`
     */
    fun navigateToSharedLinkDetail(
        title: String,
        url: String,
        imageUrl: String?,
        tags: List<String>,
        categoryId: Long?,
    )

    /** 알림 목록 화면으로 이동합니다. */
    fun navigateToAlarm()

    /**
     * 알림에서 큐레이션 상세 화면으로 이동합니다.
     *
     * 알림 payload에 월 정보가 없으므로 현재 월의 큐레이션으로 이동합니다.
     *
     * @param curationId 이동할 큐레이션 ID
     */
    fun navigateToCurationFromAlarm(curationId: Long)
}
