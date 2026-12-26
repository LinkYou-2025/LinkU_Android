package com.linku.login.presentation.ui.screen.social

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.login.presentation.ui.layout.SignUpSelectionLayout
import com.linku.login.presentation.viewmodel.SocialAuthViewModel
import com.linku.login.presentation.viewmodel.state.SocialAuthAction
import com.linku.login.presentation.viewmodel.state.SocialAuthEvent

@Composable
fun SocialInterestScreen(
    onBackClick: () -> Unit,
    viewModel: SocialAuthViewModel,
    socialToken: String,
    socialLoginType: LoginType,
    onComplete: () -> Unit
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val selectedInterests = uiState.socialLoginForm.interests

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SocialAuthEvent.CompleteProfileSuccess -> {
                // 응답 토큰으로 자동 로그인 세션 저장까지 리포지토리에서 이미 끝난 상태 -> 바로 홈으로.
                onComplete()
            }

            is SocialAuthEvent.ShowToast -> {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }

            else -> { /* 로그인 화면의 별도 ViewModel 인스턴스에서만 보내는 이벤트 */
            }
        }
    }

    SignUpSelectionLayout(
        currentStep = 3,
        titleText = buildAnnotatedString {
            append("어떤 분야의 콘텐츠를\n관심 있으신가요?")
        },
        subText = "선택해주신 관심사에 맞춰 콘텐츠를 추천해드려요",
        items = Interest.entries.toList(),
        iconPainter = { it.iconPainter },
        selectedItems = selectedInterests,
        buttonText = "완료",
        canProceed = selectedInterests.isNotEmpty() && !uiState.isLoading,
        onButtonClick = {
            viewModel.onAction(
                SocialAuthAction.CompleteProfileClicked(socialToken, socialLoginType)
            )
        },
        onToggle = { interest ->
            viewModel.onAction(SocialAuthAction.InterestToggled(interest))
        }
    )
}

// 1. 미선택
@Preview(showBackground = true, name = "소셜 관심사 선택 - 미선택")
@Composable
private fun SocialInterestScreenPreview() {
    val selectedInterests = remember { mutableStateListOf<Interest>() }

    LinkuPreview {
        SignUpSelectionLayout(
            currentStep = 3,
            titleText = buildAnnotatedString {
                append("어떤 분야의 콘텐츠를\n관심 있으신가요?")
            },
            subText = "선택해주신 관심사에 맞춰 콘텐츠를 추천해드려요",
            items = Interest.entries.toList(),
            iconPainter = { it.iconPainter },
            selectedItems = selectedInterests,
            buttonText = "완료",
            canProceed = selectedInterests.isNotEmpty(),
            onButtonClick = {},
            onToggle = { interest ->
                if (selectedInterests.contains(interest)) selectedInterests.remove(interest)
                else selectedInterests.add(interest)
            }
        )
    }
}

// 2. 선택됨
@Preview(showBackground = true, name = "소셜 관심사 선택 - 선택됨")
@Composable
private fun SocialInterestScreenSelectedPreview() {
    val selectedInterests = remember {
        mutableStateListOf(Interest.IT, Interest.DESIGN, Interest.STARTUP)
    }

    LinkuPreview {
        SignUpSelectionLayout(
            currentStep = 3,
            titleText = buildAnnotatedString {
                append("어떤 분야의 콘텐츠를\n관심 있으신가요?")
            },
            subText = "선택해주신 관심사에 맞춰 콘텐츠를 추천해드려요",
            items = Interest.entries.toList(),
            iconPainter = { it.iconPainter },
            selectedItems = selectedInterests,
            buttonText = "완료",
            canProceed = selectedInterests.isNotEmpty(),
            onButtonClick = {},
            onToggle = {}
        )
    }
}
