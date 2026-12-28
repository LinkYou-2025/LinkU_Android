package com.linku.file.presentation.deeplink

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.file.presentation.R
import com.linku.file.presentation.navigation.FileInitialLocation

/**
 * 초대를 처리하고 결과에 맞는 화면으로 넘기는 화면입니다. [InvitationViewModel]의 이벤트를 안내와 이동으로
 * 바꿉니다.
 *
 * @param viewModel 초대를 처리하는 ViewModel
 * @param onOpenFile 초대를 수락했을 때의 콜백. 파일 화면이 처음 열 위치를 전달함
 * @param onLoginRequired 로그인이 필요할 때의 콜백. 로그인한 뒤 다시 처리할 초대 토큰을 전달함
 * @param onFailed 초대를 수락하지 못했을 때의 콜백. 로그인한 상태인지 여부를 전달함
 */
@Composable
internal fun InvitationRoot(
    viewModel: InvitationViewModel,
    onOpenFile: (FileInitialLocation) -> Unit,
    onLoginRequired: (token: String) -> Unit,
    onFailed: (isLoggedIn: Boolean) -> Unit,
) {
    val context = LocalContext.current

    ObserveAsEvents(viewModel.events) { event ->
        event.messageRes?.let { messageRes ->
            Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
        }

        when (event) {
            is InvitationEvent.OpenFile -> onOpenFile(event.location)
            is InvitationEvent.LoginRequired -> onLoginRequired(event.token)
            is InvitationEvent.Failed -> onFailed(event.isLoggedIn)
        }
    }

    InvitationScreen()
}

/**
 * 초대를 처리하는 동안 보이는 진행 표시입니다.
 *
 * 화면이 열리면 스크린 리더가 처리 중이라고 읽습니다.
 *
 * @param modifier 화면 전체에 적용할 Modifier
 */
@Composable
internal fun InvitationScreen(modifier: Modifier = Modifier) {
    val processingDescription = stringResource(R.string.invitation_processing_description)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.linkuColors.white)
            .semantics { paneTitle = processingDescription },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = processingDescription },
            color = MaterialTheme.linkuColors.blue[200],
        )
    }
}

/** 이벤트를 토스트로 알릴 때 쓰는 문구입니다. 알리지 않고 이동만 하면 `null`입니다. */
@get:StringRes
private val InvitationEvent.messageRes: Int?
    get() = when (this) {
        is InvitationEvent.OpenFile ->
            R.string.share_folder_refresh_failed.takeIf { isRefreshFailed }
        is InvitationEvent.LoginRequired ->
            R.string.authentication_required.takeIf { isSessionExpired }
        is InvitationEvent.Failed -> when (reason) {
            InvitationFailureReason.INVALID -> R.string.invalid_share_link
            InvitationFailureReason.NETWORK -> R.string.network_error
            InvitationFailureReason.UNKNOWN -> R.string.undefined_behavior
        }
    }

@Preview(name = "초대 처리 중", widthDp = 412, heightDp = 915)
@Composable
private fun InvitationScreenPreview() {
    LinkuPreview {
        InvitationScreen()
    }
}
