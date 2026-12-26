package com.linku.login.presentation.ui.screen.email


import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.util.scaler
import com.linku.login.presentation.ui.item.LoginTextField
import com.linku.login.presentation.ui.item.PasswordRuleItem
import com.linku.login.presentation.ui.item.WrongRuleItem
import com.linku.login.presentation.ui.layout.SignUpStepLayout
import com.linku.login.presentation.ui.layout.SignUpStepLayoutPreview
import com.linku.login.presentation.viewmodel.SignUpViewModel
import com.linku.login.presentation.viewmodel.state.SignUpEffect


@Composable
internal fun SignUpNicknameScreen(
    onBackClick: () -> Unit,
    onNavigateToGender: () -> Unit,
    signUpViewModel: SignUpViewModel
) {
    BackHandler { onBackClick() }

    val signUpState by signUpViewModel.state.collectAsStateWithLifecycle()
    val nicknameForm = signUpState.signUpForm.nickname
    val nicknameState = signUpState.nicknameStep

    val isButtonEnabled = nicknameState.isNicknameValid &&
            nicknameState.nicknameCheckState == NicknameCheckState.Available

    LaunchedEffect(signUpViewModel.sideEffect) {
        signUpViewModel.sideEffect.collect { effect ->
            when (effect) {
                is SignUpEffect.NavigateToGender -> {
                    onNavigateToGender()
                }

                else -> { /* 딱히 할게 없네용 */
                }
            }
        }
    }

    var isNicknameFocused by remember { mutableStateOf(false) }

    SignUpStepLayout(
        currentStep = 2,
        title = "사용하실 닉네임을\n입력해주세요",
        buttonEnabled = isButtonEnabled,
        onNextClick = {
            signUpViewModel.onNicknameNextClicked()
        },
        // 입력 전엔 여유 있게(72), 필드에 커서가 활성화되면(포커스) 바로 좁힘(36)
        extraTopGap = if (isNicknameFocused) 0.scaler else 36.scaler
    ) {
        LoginTextField(
            value = nicknameForm,
            onValueChange = { signUpViewModel.onNicknameChanged(it) },
            hint = "닉네임을 입력해주세요.",
            modifier = Modifier.fillMaxWidth(),
            onFocusChanged = { isNicknameFocused = it }
        )

        Spacer(Modifier.height(10.scaler))

        when (val checkState = nicknameState.nicknameCheckState) {
            is NicknameCheckState.Duplicated -> WrongRuleItem(
                text = "이미 사용 중인 닉네임입니다.",
                modifier = Modifier.padding(start = 12.scaler)
            )
            is NicknameCheckState.Error -> WrongRuleItem(
                text = checkState.message,
                modifier = Modifier.padding(start = 12.scaler)
            )
            else -> PasswordRuleItem(
                text = "국문/영문 6자 이하",
                satisfied = nicknameState.isNicknameValid,
                modifier = Modifier.padding(start = 12.scaler)
            )
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview(showBackground = true)
@Composable
fun SignUpNicknameScreenPreview() {
    var nickname by remember { mutableStateOf("LinkU") }
    val isNicknameValid = nickname.isNotBlank() && nickname.length <= 6

    LinkuPreview {
        SignUpStepLayoutPreview(
            currentStep = 2,
            title = "사용하실 닉네임을\n입력해주세요",
            buttonEnabled = isNicknameValid,
            onNextClick = {},
            extraTopGap = if (nickname.isNotEmpty()) 0.scaler else 36.scaler
        ) {
            LoginTextField(
                value = nickname,
                onValueChange = { nickname = it },
                hint = "닉네임을 입력해주세요.",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.scaler))

            PasswordRuleItem(
                text = "국문/영문 6자 이하",
                satisfied = isNicknameValid,
                modifier = Modifier.padding(start = 12.scaler)
            )

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}