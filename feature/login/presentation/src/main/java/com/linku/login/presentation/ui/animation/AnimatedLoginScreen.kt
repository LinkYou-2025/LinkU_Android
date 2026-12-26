package com.linku.login.presentation.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.designsystem.R
import com.linku.core.designsystem.util.scaler
import com.linku.login.presentation.LoginScreen
import com.linku.login.presentation.viewmodel.SocialAuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedLoginScreen(
    onNavigateToEmailLogin: () -> Unit,
    onNavigateToSocialOnboarding: (accessToken: String, loginType: LoginType) -> Unit,
    onAnimationSkipHandled: () -> Unit,
    skipAnimation: Boolean = false,
    viewModel: SocialAuthViewModel,
    onLoginSuccess: () -> Unit = {}
) {

    // 시스템 바 숨김/복원은 MainScreen의 EdgeToEdgeSystemBars(hideSystemBars) 한 곳에서만 처리함
    // (LoginApp.kt가 "login" 화면 진입 시 edgeToEdgeSystemBars=true로 세팅함). 예전엔 여기와
    // LoginScreen이 각자 DesignSystemBars(immersive=true)를 따로 호출해서 같은 Window를
    // 서로 다른 색상값으로 중복 제어했음.
    var hasAnimated by rememberSaveable { mutableStateOf(false) }

    val logoOffsetY = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }

    val density = LocalDensity.current

    // 피그마 기준 해상도(917)를 반영한 높이 계산
    val screenHeightPx = with(density) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }

    val splashCenterY = screenHeightPx / 2f

    //기존 228f 수치를 유지하되 h() 유틸의 계산 방식과 정렬되도록 관리
    val loginLogoY = screenHeightPx * (228f / 917f)
    val startOffsetY = splashCenterY - loginLogoY

    LaunchedEffect(skipAnimation) {
        // 이메일 인증에서 돌아온 경우 → 애니메이션 완전 스킵
        if (skipAnimation) {
            logoOffsetY.snapTo(0f)
            logoAlpha.snapTo(1f)
            contentAlpha.snapTo(1f)

            onAnimationSkipHandled()
            return@LaunchedEffect
        }

        // 이미 한 번 애니메이션 했던 경우
        if (hasAnimated) {
            logoOffsetY.snapTo(0f)
            logoAlpha.snapTo(1f)
            contentAlpha.snapTo(1f)
            return@LaunchedEffect
        }

        hasAnimated = true

        // 초기 상태
        logoOffsetY.snapTo(startOffsetY)
        logoAlpha.snapTo(1f)      // ✨ 처음부터 보이게
        contentAlpha.snapTo(0f)

        // 1️⃣ 아주 천천히 위로 이동
        launch {
            logoOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 1100,           // ⭐ 길게
                    easing = LinearOutSlowInEasing
                )
            )
        }

        // 2️⃣ UI는 도착 직전에 등장
        launch {
            delay(800)
            contentAlpha.animateTo(
                1f,
                tween(
                    durationMillis = 500,
                    easing = LinearEasing
                )
            )
        }
    }

    LoginScreen(
        viewModel = viewModel,
        onLoginSuccess = onLoginSuccess,
        contentAlpha = contentAlpha.value,
        onNavigateToEmailLogin = onNavigateToEmailLogin,
        onNavigateToSocialOnboarding = onNavigateToSocialOnboarding,
        logoSlot = {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = 0,
                            y = logoOffsetY.value.toInt()
                        )
                    }
                    .graphicsLayer {
                        alpha = logoAlpha.value
                    }
            ) {
                Image(
                    painter = painterResource(R.drawable.img_login_logo),
                    contentDescription = "Login Logo",
                    modifier = Modifier
                        .width(150.scaler)
                        .height(106.scaler),
                    contentScale = ContentScale.Fit
                )
            }
        }
    )
}

