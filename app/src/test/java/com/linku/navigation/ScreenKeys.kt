package com.linku.navigation

import androidx.navigation3.runtime.NavKey
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.navigation.key.AccountSettingKey
import com.linku.core.navigation.key.AiSummaryKey
import com.linku.core.navigation.key.AlarmListKey
import com.linku.core.navigation.key.AlarmSettingKey
import com.linku.core.navigation.key.ChangePasswordKey
import com.linku.core.navigation.key.CurationDetailKey
import com.linku.core.navigation.key.CurationHistoryKey
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.CurationKeywordDetailKey
import com.linku.core.navigation.key.CurationKeywordLinksKey
import com.linku.core.navigation.key.CurationRemindKey
import com.linku.core.navigation.key.EditProfileKey
import com.linku.core.navigation.key.EmailLoginKey
import com.linku.core.navigation.key.EmailVerificationKey
import com.linku.core.navigation.key.FaqKey
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.InterestSelectionKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.MarketingAgreeKey
import com.linku.core.navigation.key.MyPageAlarmSettingKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.MyPageNoticeKey
import com.linku.core.navigation.key.NoticeKey
import com.linku.core.navigation.key.PurposeSelectionKey
import com.linku.core.navigation.key.ResetPasswordKey
import com.linku.core.navigation.key.SaveLinkKey
import com.linku.core.navigation.key.ServiceQuitKey
import com.linku.core.navigation.key.SharedLinkDetailKey
import com.linku.core.navigation.key.SignUpGenderKey
import com.linku.core.navigation.key.SignUpInterestKey
import com.linku.core.navigation.key.SignUpJobKey
import com.linku.core.navigation.key.SignUpMarketingTermsKey
import com.linku.core.navigation.key.SignUpNicknameKey
import com.linku.core.navigation.key.SignUpPasswordKey
import com.linku.core.navigation.key.SignUpPrivacyTermsKey
import com.linku.core.navigation.key.SignUpPurposeKey
import com.linku.core.navigation.key.SignUpServiceTermsKey
import com.linku.core.navigation.key.SocialGenderKey
import com.linku.core.navigation.key.SocialInterestKey
import com.linku.core.navigation.key.SocialJobKey
import com.linku.core.navigation.key.SocialMarketingTermsKey
import com.linku.core.navigation.key.SocialNicknameKey
import com.linku.core.navigation.key.SocialPrivacyTermsKey
import com.linku.core.navigation.key.SocialPurposeKey
import com.linku.core.navigation.key.SocialServiceTermsKey
import com.linku.core.navigation.key.SocialTermsKey
import com.linku.core.navigation.key.SplashKey
import com.linku.core.navigation.key.TermsListKey

/** 앱에 등록된 모든 화면의 키를 하단 바와 시스템 바 아이콘이 같은 화면끼리 묶은 목록입니다. */
internal object ScreenKeys {
    val TABS = listOf<NavKey>(HomeKey, FileKey, CurationKey, MyPageKey)

    /** 화면 전체가 그라데이션인 화면 */
    val GRADIENT = listOf<NavKey>(SplashKey, LoginKey)

    /** 위는 그라데이션이고 아래는 흰 시트인 화면 */
    val SOCIAL_TERMS: NavKey = SocialTermsKey(socialToken = "token", loginType = LoginType.KAKAO)

    /** 탭의 첫 화면이 아니고 배경이 흰 모든 화면 */
    val WHITE = listOf<NavKey>(
        InvitationKey(token = "token"),
        AlarmListKey,
        AlarmSettingKey,
        NoticeKey(1L),
        CurationDetailKey(month = "2026-12", curationId = 1L),
        CurationKeywordDetailKey(month = "2026-12"),
        CurationKeywordLinksKey(keyword = "키워드"),
        CurationRemindKey,
        CurationHistoryKey(year = 2026),
        SaveLinkKey(),
        LinkDetailKey(1L),
        SharedLinkDetailKey(title = "제목", url = "https://a.b", imageUrl = null, tags = emptyList(), categoryId = null),
        AccountSettingKey,
        EditProfileKey,
        ChangePasswordKey,
        PurposeSelectionKey,
        InterestSelectionKey,
        MyPageAlarmSettingKey,
        ServiceQuitKey,
        FaqKey,
        MyPageNoticeKey,
        TermsListKey,
        MarketingAgreeKey,
        AiSummaryKey,
        EmailLoginKey,
        ResetPasswordKey,
        SignUpServiceTermsKey,
        SignUpPrivacyTermsKey,
        SignUpMarketingTermsKey,
        EmailVerificationKey,
        SignUpPasswordKey,
        SignUpNicknameKey,
        SignUpGenderKey,
        SignUpJobKey,
        SignUpPurposeKey,
        SignUpInterestKey,
        SocialServiceTermsKey,
        SocialPrivacyTermsKey,
        SocialMarketingTermsKey,
        SocialNicknameKey,
        SocialGenderKey,
        SocialJobKey,
        SocialPurposeKey,
        SocialInterestKey,
    )

    val ALL: List<NavKey> = TABS + GRADIENT + SOCIAL_TERMS + WHITE
}
