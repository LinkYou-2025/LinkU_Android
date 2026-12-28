package com.linku.splash.presentation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.designsystem.R as DesignR
import com.linku.core.designsystem.preset.splashGradient
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.PixelScaler
import com.linku.core.presentation.mvi.ObserveAsEvents
import kotlinx.coroutines.delay
import timber.log.Timber

/**
 * 앱을 시작할 때 로고 애니메이션을 보여 주고 첫 화면을 정하는 화면입니다.
 *
 * 알림 권한을 묻는 창이 닫힌 뒤에 애니메이션을 시작합니다.
 *
 * @param onNavigateToHome 자동 로그인에 성공했을 때의 콜백
 * @param onNavigateToLogin 자동 로그인할 수 없을 때의 콜백
 */
@Composable
internal fun Splash(
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val viewModel: SplashViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val rotationAnim = remember { Animatable(0f) }
    var isGlowPhase by remember { mutableStateOf(false) }

    // 권한 요청 런쳐
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission() // 단일 권한 요청 계약
        ) {
            // 허용&거부 상관없이 팝업이 끝나면 다음으로 넘어감
            viewModel.onAction(SplashAction.OnPermissionResult)
        }

    // 첫 화면 결정은 ViewModel이 하고, 실제 이동은 호출한 쪽에 맡김
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SplashEvent.RequestNotificationPermission ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

            SplashEvent.NavigateToHome -> onNavigateToHome()
            SplashEvent.NavigateToLogin -> onNavigateToLogin()
        }
    }

    LaunchedEffect(Unit) {
        // Android 13 이상에서만 POST_NOTIFICATIONS 런타임 권한이 필요함
        viewModel.onAction(
            SplashAction.OnPermissionCheck(
                isPermissionRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            )
        )
    }

    LaunchedEffect(state.isPermissionChecked) {
        if (!state.isPermissionChecked) return@LaunchedEffect // 알람 팝업 작업이 완료되기 전까지 대기

        Timber.tag("Splash").d("Splash 시작됨")
        rotationAnim.animateTo(
            targetValue = 180f,
            animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
        )

        Timber.tag("Splash").d("Glow Phase 진입")
        isGlowPhase = true
        delay(700)

        delay(800)
        Timber.tag("Splash").d("Splash 종료, 첫 화면 결정 요청")
        viewModel.onAction(SplashAction.OnAnimationFinish) //애니메이션 끝났음
    }

    // 배경 색상 보간용 progress
    val progress = (rotationAnim.value / 180f).coerceIn(0f, 1f)

    BoxWithConstraints (
        modifier = Modifier
            .fillMaxSize()
            .background(splashGradient(MaterialTheme.linkuColors, progress, isGlowPhase)),
        contentAlignment = Alignment.Center
    ) {
        val ps = PixelScaler(
            maxWidth = this.maxWidth,
            maxHeight = this.maxHeight,
            baseWidth = 412.dp,
            baseHeight = 917.dp
        )

        with(ps){

            Image(
                painter = painterResource(id = DesignR.drawable.img_splash_logo),
                contentDescription = "Splash Logo",
                modifier = Modifier
                    .size(256.dp.scaled())
                    .padding(all = 34.dp.scaled())
                    .align(Alignment.Center)
                    .graphicsLayer {
                        rotationZ = rotationAnim.value
                    }
            )

            Crossfade(
                targetState = isGlowPhase,
                label = "imageCrossfade"
            ) { isFirst ->

                if (isFirst) {
                    // Glow 로고 (더 크게!)
                    Image(
                        painter = painterResource(id = DesignR.drawable.img_splash_logo_glow),
                        contentDescription = "Splash Logo Glow",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(256.dp.scaled())
//                            .graphicsLayer {
//                                rotationZ = rotationAnim.value
//                            }
                    )
                }
            }
        }

    }
}
