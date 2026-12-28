package com.linku.login.presentation.ui.screen.email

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
import com.linku.login.presentation.model.SignUpStatus
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.login.presentation.ui.layout.SignUpSelectionLayout
import com.linku.login.presentation.viewmodel.SharedSignUpViewModel
import com.linku.login.presentation.viewmodel.state.SignUpAction
import com.linku.login.presentation.viewmodel.state.SignUpEvent

@Composable
internal fun InterestContentScreen(
    onBackClick: () -> Unit,
    onSignUpSuccess: () -> Unit,
    signUpViewModel: SharedSignUpViewModel
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val signUpState by signUpViewModel.state.collectAsStateWithLifecycle()
    val selectedInterests = signUpState.signUpForm.interestList

    // "다음"을 누르면 회원가입 API 호출 → 토큰 저장(자동 로그인)까지 리포지토리에서 처리됨.
    // 요청 진행 중에는 버튼을 비활성화해서 중복 제출을 막음.
    val isSigningUp = signUpState.signUpStatus is SignUpStatus.Loading

    // 다른 단계의 화면이 결과를 가져가지 않도록 가입을 요청하는 이 화면에서만 이벤트를 수집함
    ObserveAsEvents(signUpViewModel.events) { event ->
        when (event) {
            is SignUpEvent.NavigateToHome -> {
                onSignUpSuccess()
            }

            is SignUpEvent.ShowToast -> {
                Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()
            }
        }
    }

    SignUpSelectionLayout(
        currentStep = 3,
        titleText = buildAnnotatedString {
            append("어떤 분야의 콘텐츠를\n관심 있으신가요? ")
        },
        subText = "선택해주신 관심사에 맞춰 콘텐츠를 추천해드려요",
        items = Interest.entries.toList(),
        iconPainter = { it.iconPainter },
        selectedItems = selectedInterests,
        buttonText = "다음",
        canProceed = selectedInterests.isNotEmpty() && !isSigningUp,
        onButtonClick = {
            signUpViewModel.onAction(SignUpAction.SignUpClicked)
        },
        onToggle = { interest ->
            signUpViewModel.onAction(SignUpAction.InterestToggled(interest))
        }
    )
}

// 1. 미선택
@Preview(showBackground = true, name = "관심사 선택 - 미선택")
@Composable
private fun InterestContentScreenPreview() {
    val selectedInterests = remember { mutableStateListOf<Interest>() }

    LinkuPreview {
        SignUpSelectionLayout(
            currentStep = 3,
            titleText = buildAnnotatedString {
                append("어떤 분야의 콘텐츠를\n관심 있으신가요? ")
            },
            subText = "선택해주신 관심사에 맞춰 콘텐츠를 추천해드려요",
            items = Interest.entries.toList(),
            iconPainter = { it.iconPainter },
            selectedItems = selectedInterests,
            buttonText = "다음",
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
@Preview(showBackground = true, name = "관심사 선택 - 선택됨")
@Composable
private fun InterestContentScreenSelectedPreview() {
    val selectedInterests = remember {
        mutableStateListOf(Interest.IT, Interest.DESIGN, Interest.STARTUP)
    }

    LinkuPreview {
        SignUpSelectionLayout(
            currentStep = 3,
            titleText = buildAnnotatedString {
                append("어떤 분야의 콘텐츠를\n관심 있으신가요? ")
            },
            subText = "선택해주신 관심사에 맞춰 콘텐츠를 추천해드려요",
            items = Interest.entries.toList(),
            iconPainter = { it.iconPainter },
            selectedItems = selectedInterests,
            buttonText = "다음",
            canProceed = selectedInterests.isNotEmpty(),
            onButtonClick = {},
            onToggle = {}
        )
    }
}

