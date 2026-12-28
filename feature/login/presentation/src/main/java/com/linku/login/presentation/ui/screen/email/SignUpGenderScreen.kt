package com.linku.login.presentation.ui.screen.email


import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.auth.Gender
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.util.scaler
import com.linku.login.presentation.ui.item.OptionButton
import com.linku.login.presentation.ui.layout.SignUpStepLayout
import com.linku.login.presentation.ui.layout.SignUpStepLayoutPreview
import com.linku.login.presentation.viewmodel.SharedSignUpViewModel
import com.linku.login.presentation.viewmodel.state.SignUpAction


@Composable
internal fun SignUpGenderScreen(
    onBackClick: () -> Unit,
    onNavigateToJob: () -> Unit,
    signUpViewModel: SharedSignUpViewModel
) {
    BackHandler { onBackClick() }

    val uiState by signUpViewModel.state.collectAsStateWithLifecycle()
    val selectedGender = uiState.signUpForm.gender
    val isButtonEnabled = selectedGender != Gender.NONE

    SignUpStepLayout(
        currentStep = 2,
        title = "성별을\n선택해주세요",
        buttonEnabled = isButtonEnabled,
        onNextClick = onNavigateToJob
    ) {
        Spacer(Modifier.height(4.scaler)) // layout 32 + 4 = 기존 36과 동일

        OptionButton(
            text = "남성",
            selected = selectedGender == Gender.MALE,
            onClick = { signUpViewModel.onAction(SignUpAction.GenderChanged(Gender.MALE)) }
        )

        Spacer(Modifier.height(10.scaler))

        OptionButton(
            text = "여성",
            selected = selectedGender == Gender.FEMALE,
            onClick = { signUpViewModel.onAction(SignUpAction.GenderChanged(Gender.FEMALE)) }
        )

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview(showBackground = true, name = "성별 선택 - 프리뷰")
@Composable
fun SignUpGenderScreenPreview() {
    var selectedGender by remember { mutableStateOf(Gender.FEMALE) }
    val isButtonEnabled = selectedGender != Gender.NONE

    LinkuPreview {
        SignUpStepLayoutPreview(
            currentStep = 2,
            title = "성별을\n선택해주세요",
            buttonEnabled = isButtonEnabled,
            onNextClick = {}
        ) {
            Spacer(Modifier.height(4.scaler))

            OptionButton(
                text = "남성",
                selected = selectedGender == Gender.MALE,
                onClick = { selectedGender = Gender.MALE }
            )

            Spacer(Modifier.height(10.scaler))

            OptionButton(
                text = "여성",
                selected = selectedGender == Gender.FEMALE,
                onClick = { selectedGender = Gender.FEMALE }
            )

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}