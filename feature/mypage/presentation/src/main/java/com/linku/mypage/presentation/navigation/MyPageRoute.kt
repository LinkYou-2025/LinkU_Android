package com.linku.mypage.presentation.navigation

import com.linku.core.navigation.LinkuRoute

/**
 * 마이페이지 하위 화면의 라우트 경로를 정의합니다.
 *
 * 하위 화면은 항상 마이페이지 첫 화면([LinkuRoute.MY_PAGE]) 위에 쌓이며, 앱이 라우트만 보고 하단 바를
 * 숨길 수 있도록 모두 첫 화면의 경로를 접두사로 사용합니다.
 */
internal object MyPageRoute {
    private const val ROOT = LinkuRoute.MY_PAGE

    /** 계정 설정 화면 경로 */
    const val ACCOUNT = "$ROOT/account"

    /** 프로필 수정 화면 경로 */
    const val EDIT_PROFILE = "$ROOT/edit_profile"

    /** 비밀번호 변경 화면 경로 */
    const val CHANGE_PASSWORD = "$ROOT/change_password"

    /** 맞춤 정보의 목적 선택 화면 경로 */
    const val PURPOSE_SELECTION = "$ROOT/purpose_selection"

    /** 맞춤 정보의 관심사 선택 화면 경로. 목적 선택 화면에서 이어짐 */
    const val INTEREST_SELECTION = "$ROOT/interest_selection"

    /** 알림 설정 화면 경로. 홈과 알림 목록에서 여는 [LinkuRoute.ALARM_SETTING]과 별개임 */
    const val ALARM_SETTING = "$ROOT/alarm_setting"

    /** 서비스 탈퇴 화면 경로 */
    const val QUIT = "$ROOT/quit"

    /** 자주 묻는 질문 화면 경로 */
    const val FAQ = "$ROOT/faq"

    /** 공지 사항 화면 경로 */
    const val NOTICE = "$ROOT/notice"

    /** 약관 목록 화면 경로 */
    const val TERMS = "$ROOT/terms"

    /** 마케팅 수신 동의 화면 경로 */
    const val MARKETING_AGREE = "$ROOT/marketing_agree"

    /** AI 요약 링크 목록 화면 경로 */
    const val AI_SUMMARY = "$ROOT/ai_summary"
}
