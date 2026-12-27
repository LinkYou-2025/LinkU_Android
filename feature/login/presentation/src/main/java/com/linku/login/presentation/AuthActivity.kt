package com.linku.login.presentation

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.login.presentation.navigation.LoginApp
import com.linku.login.presentation.viewmodel.LoginViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * 로그인과 회원가입 플로우만 담당하는 Activity입니다.
 *
 * 앱의 메인 화면([com.linku.login.presentation.AuthActivityContract]를 호출한 쪽)이 뒤에 살아 있는 상태로 이 화면을
 * 결과 대기 방식으로 엽니다. 로그인에 성공하면 [android.app.Activity.RESULT_OK]를 돌려주고 종료하며,
 * 이후의 화면 전환과 보류된 딥링크 처리는 호출한 쪽이 이어받습니다.
 *
 * 로그인 루트 화면에서 뒤로가기를 누르면 앱 전체 작업을 종료합니다. 로그인 플로우 내부의 이전 화면 이동은
 * [LoginApp]의 내비게이션이 먼저 처리합니다.
 */
@AndroidEntryPoint
class AuthActivity : ComponentActivity() {

    /**
     * 로그인 플로우 Compose UI를 구성하고 로그인 루트에서의 뒤로가기 동작을 등록합니다.
     *
     * @param savedInstanceState 이전 Activity 인스턴스에서 복원할 상태
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 바를 투명하게 두어 화면의 배경이 그 뒤까지 이어지게 함. auto가 아닌 스타일은
        // 3버튼 내비게이션의 반투명 배경도 끔. 로그인이 그라데이션이므로 흰 아이콘으로 시작
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        // Compose의 BackHandler보다 먼저 등록해 우선순위를 가장 낮게 둡니다. 로그인 플로우 내부에서
        // 처리할 이전 화면이 없을 때만 앱 작업 전체를 종료합니다.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    finishAffinity()
                }
            },
        )

        setContent {
            ThemeProvider {
                AuthScreenShell {
                    val loginViewModel: LoginViewModel = hiltViewModel()

                    LoginApp(
                        loginViewModel = loginViewModel,
                        onLoginSuccess = {
                            setResult(RESULT_OK)
                            finish()
                            // 닫히는 전환 애니메이션을 없애 메인 화면의 자리표시자가 비치지 않게 합니다.
                            @Suppress("DEPRECATION")
                            overridePendingTransition(0, 0)
                        },
                    )
                }
            }
        }
    }
}

/**
 * 로그인 플로우의 화면에 하단과 키보드 인셋을 주는 공통 틀입니다.
 *
 * @param content 로그인 UI를 그리는 콘텐츠
 */
@Composable
private fun AuthScreenShell(content: @Composable () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
        ),
        modifier = Modifier.fillMaxSize(),
        // 화면이 그려지기 전 첫 프레임에 흰색 대신 창 배경의 그라데이션이 비치게 함
        containerColor = Color.Transparent,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            content()
        }
    }
}
