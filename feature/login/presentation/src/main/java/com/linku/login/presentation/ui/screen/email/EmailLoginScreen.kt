package com.linku.login.presentation.ui.screen.email

import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.login.presentation.model.LoginStatus
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler
import com.linku.core.designsystem.component.GradientButtonCore
import com.linku.core.designsystem.component.ModalWindow
import com.linku.login.presentation.ui.item.LoginTextField
import com.linku.login.presentation.ui.item.PasswordLoginTextField
import com.linku.login.presentation.viewmodel.LoginViewModel
import com.linku.login.presentation.viewmodel.state.LoginAction
import com.linku.login.presentation.viewmodel.state.LoginState

@Composable
fun EmailLoginScreen(
    loginViewModel: LoginViewModel? = null,
    showRecoverModal: Boolean = false,
    onDismissRecoverModal: () -> Unit = {},
    onSignUpClick: () -> Unit,
    onResetPasswordClick: () -> Unit,
    onLoginSuccess: () -> Unit = {}
) {

    val focusManager = LocalFocusManager.current
    val colorTheme = MaterialTheme.linkuColors
    val density = LocalDensity.current

    val uiState by loginViewModel?.state?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(LoginState()) }
    val loginStatus = uiState.loginStatus

    val windowInfo = LocalWindowInfo.current
    val containerSize = windowInfo.containerSize
    val containerWidthDp = with(density) { containerSize.width.toDp() }
    val containerHeightDp = with(density) { containerSize.height.toDp() }

    // loginViewModel은 auth_graph 전체에 스코프돼 있어 이 화면을 벗어나도(뒤로가기, 회원가입/
    // 비밀번호 재설정 이동 등) 입력값이 그대로 남아있음. 이 화면이 컴포지션에서 사라질 때
    // 이메일/비밀번호를 초기화해서, 다시 들어왔을 때 이전 입력값이 보이지 않게 한다.
    DisposableEffect(Unit) {
        onDispose {
            loginViewModel?.onAction(LoginAction.ClearInput)
        }
    }

    val isEmailValid = Patterns.EMAIL_ADDRESS.matcher(uiState.email).matches()
    val isFormValid = uiState.email.isNotBlank() && uiState.password.isNotBlank() && isEmailValid

    val isInPreview = LocalInspectionMode.current
    val imeBottom = if (isInPreview) 0 else WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottom > 0
    val buttonOffsetY = if (isKeyboardOpen) 0.dp else (-4.scaler)


    val logoRatio = if (isKeyboardOpen) 102f / 917f else 262f / 917f //키보드 활성화 전, 후
    val logoTopPadding = containerHeightDp * logoRatio

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorTheme.white)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            //  로고 위치 (비율 기반, 전체가 같이 이동)
            Spacer(modifier = Modifier.height(logoTopPadding))

            Image(
                painter = painterResource(id = R.drawable.ic_logo_color_login_email),
                contentDescription = "LinkU Logo",
                modifier = Modifier
                    .width((84.scaler))
                    .height((60.scaler)),
                contentScale = ContentScale.Fit
            )


            Spacer(Modifier.height((8.scaler)))

            Text(
                text = "Link U, Think You",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight(400),
                    color = colorTheme.gray[600],
                    textAlign = TextAlign.Center
                )
            )

            Spacer(Modifier.height((40.scaler)))

            // 입력 영역
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = (20.scaler)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LoginTextField(
                    value = uiState.email,
                    onValueChange = { loginViewModel?.onAction(LoginAction.EmailChanged(it)) },
                    hint = "이메일",
                    keyboardType = KeyboardType.Email
                )

                Spacer(Modifier.height((10.scaler)))

                PasswordLoginTextField(
                    value = uiState.password,
                    onValueChange = { loginViewModel?.onAction(LoginAction.PasswordChanged(it)) }
                )

                // 에러 메시지 추가
                if (loginStatus is LoginStatus.Error) {
                    Spacer(Modifier.height(12.scaler))

                    Box(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = loginStatus.errorType.message,
                            fontSize = 13.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight(400),
                            color = colorTheme.negative,
                            modifier = Modifier.padding(start = 22.scaler)  // 오른쪽으로 22만큼
                        )
                    }
                }
            }

            Spacer(Modifier.height((45.scaler)))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = (20.scaler))
                    .offset(y = buttonOffsetY)
            ) {
                GradientButtonCore(
                    text = "로그인하기",
                    enabled = isFormValid && loginStatus !is LoginStatus.Loading, //로딩 중 비활성화.
                    onClick = { loginViewModel?.onAction(LoginAction.LoginClicked) }
                )
            }

            Spacer(Modifier.height((20.scaler)))

            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .heightIn(min = 30.scaler), // 클릭 영역 확보를 위한 최소 높이 (폰트 확대 시 자연스럽게 늘어남)
                horizontalArrangement = Arrangement.spacedBy(
                    25.dp,
                    alignment = Alignment.CenterHorizontally
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "비밀번호 재설정",
                    fontSize = 15.sp,
                    color = colorTheme.gray[600],
                    modifier = Modifier
                        .noRippleClickable {
                            onResetPasswordClick()
                            //loginViewModel?.onResetPasswordClicked()
                        }
                )
                Text(
                    text = "|",
                    fontSize = 14.sp,
                    color = colorTheme.gray[600],
                    style = TextStyle(
                        baselineShift = BaselineShift(0.3f)  // 약간 위로 올림
                    )
                )
                Text(
                    text = "회원가입",
                    fontSize = 15.sp,
                    color = colorTheme.gray[600],
                    modifier = Modifier
                        .noRippleClickable {
                            focusManager.clearFocus()
                            onSignUpClick()
                            //loginViewModel?.onSignUpClicked()
                        }
                )
            }
        }

        // 탈퇴 유예기간(INACTIVE) 계정으로 로그인 시도 시 노출되는 복구 확인 모달
        // ModalWindow(2버튼 오버로드)는 onOkay/onNegativeClick 클릭 시에도 onDismiss를 함께 호출하는
        // 설계라서, 버튼으로 인한 onDismiss 호출과 실제 외부 영역 클릭으로 인한 dismiss를 여기서
        // 구분해야 함. 구분하지 않으면 "계정 복구" 클릭 직후 onDismiss가 dismissRecoverModal()을 호출해
        // recoverAccount()가 네트워크 응답을 받기도 전에 pendingRecoverLoginResult를 null로 지우고
        // authPreference까지 clear()해버려 복구가 성공해도 홈으로 못 가는 레이스가 있었음.
        var recoverModalActionTaken by remember { mutableStateOf(false) }

        ModalWindow(
            visible = showRecoverModal,
            onOkay = {
                recoverModalActionTaken = true
                loginViewModel?.onAction(LoginAction.RecoverAccountClicked)
                onDismissRecoverModal()
            },
            onNegativeClick = {
                recoverModalActionTaken = true
                loginViewModel?.onAction(LoginAction.KeepWithdrawnClicked)
                onDismissRecoverModal()
            },
            onDismiss = {
                // 버튼 클릭으로 인한 호출이면 이미 recoverAccount()/keepWithdrawn()이 처리했으므로
                // dismissRecoverModal()을 또 호출하지 않음. 순수 외부 영역 클릭일 때만 호출함.
                if (!recoverModalActionTaken) {
                    loginViewModel?.onAction(LoginAction.RecoverModalDismissed)
                }
                recoverModalActionTaken = false
                onDismissRecoverModal()
            },
            positiveText = "계정 복구",
            negativeText = "탈퇴 유지",
            title = "탈퇴 처리 중인 계정입니다."
        ) {
            Text(
                text = "지금 로그인하면 계정이 즉시 복구됩니다.\n14일이 지나면 모든 정보가 삭제돼요.",
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight(400),
                    color = colorTheme.gray[600],
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}


@Preview(
    name = "Email Login – Keyboard OFF",
    showBackground = true
)
@Composable
fun EmailLoginPreview() {
    LinkuPreview {
        EmailLoginScreen(
            loginViewModel = null,
            onSignUpClick = {},
            onResetPasswordClick = {},
            onLoginSuccess = {}
        )
    }
}




