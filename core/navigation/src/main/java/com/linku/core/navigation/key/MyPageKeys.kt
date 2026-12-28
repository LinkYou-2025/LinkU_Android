package com.linku.core.navigation.key

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** 마이페이지 탭의 첫 화면 */
@Serializable
data object MyPageKey : TabKey

/** 계정 설정 화면 */
@Serializable
data object AccountSettingKey : NavKey

/** 프로필 수정 화면 */
@Serializable
data object EditProfileKey : NavKey

/** 비밀번호 변경 화면 */
@Serializable
data object ChangePasswordKey : NavKey

/** 맞춤 정보의 목적 선택 화면 */
@Serializable
data object PurposeSelectionKey : NavKey

/** 맞춤 정보의 관심사 선택 화면. 항상 [PurposeSelectionKey] 위에 쌓임 */
@Serializable
data object InterestSelectionKey : NavKey

/** 마이페이지에서 여는 알림 설정 화면. 알림 목록에서 여는 [AlarmSettingKey]와 별개임 */
@Serializable
data object MyPageAlarmSettingKey : NavKey

/** 서비스 탈퇴 화면 */
@Serializable
data object ServiceQuitKey : NavKey

/** 자주 묻는 질문 화면 */
@Serializable
data object FaqKey : NavKey

/** 공지 사항 목록 화면 */
@Serializable
data object MyPageNoticeKey : NavKey

/** 약관 목록 화면 */
@Serializable
data object TermsListKey : NavKey

/** 마케팅 수신 동의 화면 */
@Serializable
data object MarketingAgreeKey : NavKey

/** AI가 요약한 링크 목록 화면 */
@Serializable
data object AiSummaryKey : NavKey
