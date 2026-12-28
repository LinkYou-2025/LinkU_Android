package com.linku.login.presentation.ui.screen.email

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.login.presentation.ui.layout.SignUpSelectionLayout
import com.linku.login.presentation.viewmodel.SharedSignUpViewModel
import com.linku.login.presentation.viewmodel.state.SignUpAction

@Composable
internal fun InterestPurposeScreen(
    onBackClick: () -> Unit,
    onNavigateToInterest: () -> Unit,
    signUpViewModel: SharedSignUpViewModel
) {
    BackHandler { onBackClick() }

    val signUpState by signUpViewModel.state.collectAsStateWithLifecycle()
    val selectedPurposes = signUpState.signUpForm.purposeList


    SignUpSelectionLayout(
        currentStep = 3,
        titleText = buildAnnotatedString {
            append("어떤 목적으로 링크를\n저장하고 싶으신가요?")
        },
        subText = "선택해주신 목적에 맞춰 콘텐츠를 추천해드려요",
        items = Purpose.entries.toList(),
        iconPainter = { it.iconPainter },
        selectedItems = selectedPurposes,
        buttonText = "다음",
        canProceed = selectedPurposes.isNotEmpty(),
        onButtonClick = onNavigateToInterest,
        onToggle = { purpose ->
            signUpViewModel.onAction(SignUpAction.PurposeToggled(purpose))
        }
    )
}

// 1. 미선택
@Preview
@Composable
private fun InterestPurposeScreenPreview() {
    val selectedPurposes = remember { mutableStateListOf<Purpose>() }

    LinkuPreview {
        SignUpSelectionLayout(
            currentStep = 3,
            titleText = buildAnnotatedString {
                append("어떤 목적으로 링크를\n저장하고 싶으신가요? ")

            },
            subText = "선택해주신 목적에 맞춰 콘텐츠를 추천해드려요",
            items = Purpose.entries.toList(),
            iconPainter = { it.iconPainter },
            selectedItems = selectedPurposes,
            buttonText = "다음",
            canProceed = selectedPurposes.isNotEmpty(),
            onButtonClick = {},
            onToggle = { purpose ->
                if (selectedPurposes.contains(purpose)) selectedPurposes.remove(purpose)
                else selectedPurposes.add(purpose)
            }
        )
    }
}

// 2. 선택됨
@Preview
@Composable
private fun InterestPurposeScreenSelectedPreview() {
    val selectedPurposes = remember {
        mutableStateListOf(Purpose.CAREER, Purpose.SIDE_PROJECT, Purpose.STUDY)
    }

    LinkuPreview {
        SignUpSelectionLayout(
            currentStep = 3,
            titleText = buildAnnotatedString {
                append("어떤 목적으로 링크를\n저장하고 싶으신가요? ")
            },
            subText = "선택해주신 목적에 맞춰 콘텐츠를 추천해드려요",
            items = Purpose.entries.toList(),
            iconPainter = { it.iconPainter },
            selectedItems = selectedPurposes,
            buttonText = "다음",
            canProceed = selectedPurposes.isNotEmpty(),
            onButtonClick = {},
            onToggle = {}
        )
    }
}





