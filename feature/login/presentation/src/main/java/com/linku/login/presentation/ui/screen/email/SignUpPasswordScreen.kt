package com.linku.login.presentation.ui.screen.email

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler
import com.linku.login.presentation.ui.item.PasswordLoginTextField
import com.linku.login.presentation.ui.item.PasswordRuleItem
import com.linku.login.presentation.ui.item.WrongRuleItem
import com.linku.login.presentation.ui.layout.SignUpStepLayout
import com.linku.login.presentation.ui.layout.SignUpStepLayoutPreview
import com.linku.login.presentation.viewmodel.SignUpViewModel
import com.linku.login.presentation.viewmodel.state.SignUpEffect

@Composable
internal fun SignUpPasswordScreen(
    onBackClick: () -> Unit,
    onNavigateToNickname: () -> Unit,
    signUpViewModel: SignUpViewModel
) {
    BackHandler { onBackClick() }

    val colorTheme = MaterialTheme.linkuColors
    val passwordUiState by signUpViewModel.state.collectAsStateWithLifecycle()
    val passwordState = passwordUiState.passwordStep


    // 화면 재진입시 리셋.
    LaunchedEffect(Unit) {
        signUpViewModel.onPasswordChanged("")
        signUpViewModel.onConfirmPasswordChanged("")
    }

    LaunchedEffect(signUpViewModel.sideEffect) {
        signUpViewModel.sideEffect.collect { effect ->
            when (effect) {
                is SignUpEffect.NavigateToNickname -> {
                    onNavigateToNickname()
                }

                else -> { /* 딱히 할 게 없네용 형상 남김 */
                }
            }
        }
    }

    var isPasswordFocused by remember { mutableStateOf(false) }
    var isConfirmFocused by remember { mutableStateOf(false) }

    SignUpStepLayout(
        currentStep = 1,
        title = "사용하실 비밀번호를\n입력해주세요",
        buttonEnabled = passwordState.canProceed,
        onNextClick = {
            signUpViewModel.onPasswordNextClicked()
        },
        // 입력 전엔 여유 있게(72), 필드에 커서가 활성화되면(포커스) 바로 좁힘(36)
        extraTopGap = if (isPasswordFocused || isConfirmFocused) 0.scaler else 36.scaler
    ) {
        PasswordLoginTextField(
            value = passwordUiState.signUpForm.password,
            onValueChange = { signUpViewModel.onPasswordChanged(it) },
            hint = "비밀번호를 입력해주세요.",
            onFocusChanged = { isPasswordFocused = it }
        )

        Spacer(Modifier.height(10.scaler))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.scaler),
            horizontalArrangement = Arrangement.spacedBy(8.scaler)
        ) {
            PasswordRuleItem(
                text = "영문, 숫자, 특수기호 조합",
                satisfied = passwordState.isComplex,
                modifier = Modifier.weight(1f)
            )
            PasswordRuleItem(
                text = "8~20자",
                satisfied = passwordState.isLengthValid,
                modifier = Modifier.weight(1f)
            )
        }

        if (passwordState.isPasswordValid) {
            Spacer(Modifier.height(20.scaler))

            PasswordLoginTextField(
                value = passwordState.confirmPassword,
                onValueChange = { signUpViewModel.onConfirmPasswordChanged(it) },
                hint = "비밀번호를 확인해주세요.",
                onFocusChanged = { isConfirmFocused = it }
            )

            if (passwordState.confirmPassword.isNotEmpty() && !passwordState.doPasswordsMatch) {
                Spacer(Modifier.height(6.scaler))
                WrongRuleItem(
                    text = "비밀번호가 일치하지 않습니다. 다시 입력해주세요.",
                    modifier = Modifier.padding(start = 8.scaler)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}


@Preview(showBackground = true)
@Composable
fun SignUpPasswordScreenPreview() {
    LinkuPreview {
        SignUpStepLayoutPreview(
            currentStep = 1,
            title = "사용하실 비밀번호를\n입력해주세요",
            buttonEnabled = true,
            extraTopGap = 0.scaler
        ) {
            PasswordLoginTextField(
                value = "Test@1234",
                onValueChange = {},
                hint = "비밀번호를 입력해주세요."
            )

            Spacer(Modifier.height(10.scaler))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.scaler)
            ) {
                PasswordRuleItem(
                    text = "영문, 숫자, 특수기호 조합",
                    satisfied = true,
                    modifier = Modifier.weight(1f)
                )
                PasswordRuleItem(text = "8~20자", satisfied = true, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.scaler))

            PasswordLoginTextField(
                value = "Test@1234",
                onValueChange = {},
                hint = "비밀번호를 확인해주세요."
            )

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}