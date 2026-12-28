package com.linku.navigation


import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.linku.core.navigation.key.TabKey
import com.linku.findActivity

/**
 * 탭의 첫 화면에서 더 돌아갈 곳이 없으면 뒤로 가기를 두 번 눌러야 앱을 나가게 합니다.
 *
 * `NavDisplay`보다 먼저 호출해야 화면이 처리하지 않은 뒤로 가기만 받습니다.
 *
 * @param appState 현재 화면을 제공하고 뒤로 이동할 [AppState]
 */
@Composable
internal fun DoubleBackToExitIfTop(appState: AppState) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var lastBackPressed by rememberSaveable { mutableLongStateOf(0L) }

    BackHandler(enabled = appState.navigation.currentKey is TabKey) {
        // 돌아갈 화면이 남아 있으면 앱을 나가지 않음
        if (appState.navigator.goBack()) return@BackHandler

        val now = System.currentTimeMillis()
        if (now - lastBackPressed < 2000L) {
            activity?.finish()
        } else {
            Toast.makeText(context, "뒤로 한 번 더 누르면 종료됩니다.", Toast.LENGTH_SHORT).show()
            lastBackPressed = now
        }
    }
}
