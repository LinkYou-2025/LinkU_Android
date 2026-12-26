package com.linku.login.presentation.ui.screen.email

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.auth.Job
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.util.scaler
import com.linku.login.presentation.ui.item.OptionButton
import com.linku.login.presentation.ui.layout.SignUpStepLayout
import com.linku.login.presentation.ui.layout.SignUpStepLayoutPreview
import com.linku.login.presentation.viewmodel.SignUpViewModel
import com.linku.login.presentation.viewmodel.state.SignUpEffect

@Composable
internal fun SignUpJobScreen(
    onBackClick: () -> Unit,
    onNavigateToPurpose: () -> Unit,
    signUpViewModel: SignUpViewModel
) {
    BackHandler { onBackClick() }

    val signUpState by signUpViewModel.state.collectAsStateWithLifecycle()
    val selectedJobId = signUpState.signUpForm.jobId

    val jobs = Job.getAllJobs()
    val isButtonEnabled = selectedJobId > 0

    LaunchedEffect(signUpViewModel.sideEffect) {
        signUpViewModel.sideEffect.collect { effect ->
            when (effect) {
                is SignUpEffect.NavigateToPurpose -> {
                    onNavigateToPurpose()
                }

                else -> { /* 여기도 딱히 할게 없네용 현식상 남김. */
                }
            }
        }
    }

    SignUpStepLayout(
        currentStep = 2,
        title = "현재 하고 계신 일이나\n활동을 알려주세요",
        buttonEnabled = isButtonEnabled,
        onNextClick = {
            signUpViewModel.onJobNextClicked()
        }
    ) {
        Spacer(Modifier.height(4.scaler)) // layout 32 + 4 = 기존 36과 동일

        jobs.forEach { job ->
            OptionButton(
                text = job.displayName,
                selected = selectedJobId == job.id,
                onClick = { signUpViewModel.onJobSelected(job.id) }
            )
            Spacer(Modifier.height(12.scaler))
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview(showBackground = true, name = "직업 선택 - 프리뷰")
@Composable
fun SignUpJobScreenPreview() {
    var selectedJobId by remember { mutableIntStateOf(3) }
    val jobs = Job.getAllJobs()

    LinkuPreview {
        SignUpStepLayoutPreview(
            currentStep = 2,
            title = "현재 하고 계신 일이나\n활동을 알려주세요",
            buttonEnabled = selectedJobId > 0,
            onNextClick = {}
        ) {
            Spacer(Modifier.height(4.scaler))

            jobs.forEach { job ->
                OptionButton(
                    text = job.displayName,
                    selected = selectedJobId == job.id,
                    onClick = { selectedJobId = job.id }
                )
                Spacer(Modifier.height(12.scaler))
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}