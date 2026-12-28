package com.linku.link.presentation.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.linku.core.designsystem.R
import com.linku.core.designsystem.component.TimedCustomToastMessage
import com.linku.core.domain.model.link.JobType
import com.linku.link.presentation.R as LinkR
import com.linku.link.presentation.viewmodel.SaveLinkAction
import com.linku.link.presentation.viewmodel.SaveLinkState
import com.linku.core.designsystem.component.GradientButtonStyle
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.SaveLinkFieldStyle
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont
import com.linku.link.presentation.component.EmotionSelect
import com.linku.link.presentation.component.SituationSelect
import com.linku.link.presentation.util.toTempFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** 링크 제목 입력에 허용되는 최대 글자 수입니다. */
private const val MAX_LINK_TITLE_LENGTH = 60

/** 직업을 조회하기 전에 상황 목록을 정하는 직업 ID입니다. */
private const val DEFAULT_JOB_ID = 3L

/**
 * 새 링크에 필요한 URL, 제목, 이미지, 메모 및 분류 정보를 입력하는 화면입니다.
 *
 * 메모를 편집할 때는 글자 수 카운터가 IME 상단에 정렬될 수 있도록 스크롤 위치를 조정합니다.
 *
 * @param state 작성한 내용과 저장 상태
 * @param onAction ViewModel이 처리할 입력을 전달하는 콜백
 * @param toastMessage 토스트로 안내할 문구. 안내할 내용이 없으면 `null`
 * @param onToastDismiss 토스트의 표시 시간이 끝났을 때의 콜백
 * @param onImageLoadFailed 고른 이미지를 파일로 옮기지 못했을 때의 콜백
 * @param onBack 뒤로 가기를 눌렀을 때의 콜백
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SaveLinkScreen(
    state: SaveLinkState,
    onAction: (SaveLinkAction) -> Unit,
    toastMessage: String?,
    onToastDismiss: () -> Unit,
    onImageLoadFailed: () -> Unit,
    onBack: () -> Unit,
) {
    val url = state.url
    val title = state.title
    val memo = state.memo

    val colors = MaterialTheme.linkuColors
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val contentScrollState = rememberScrollState()
    val imeInsets = WindowInsets.ime
    val imeAnimationTargetInsets = WindowInsets.imeAnimationTarget

    val currentOnAction by rememberUpdatedState(onAction)
    val currentOnImageLoadFailed by rememberUpdatedState(onImageLoadFailed)

    var isMemoFocused by remember { mutableStateOf(false) }
    var scrollViewportBottomInWindow by remember { mutableFloatStateOf(Float.NaN) }
    var memoCounterBottomInWindow by remember { mutableFloatStateOf(Float.NaN) }

    val imeBottom = imeInsets.getBottom(density)
    val shouldPrioritizeMemoAboveIme = isMemoFocused && imeBottom > 0

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult

        coroutineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    uri.toTempFile(context)
                }
            }.onSuccess { tempImage ->
                currentOnAction(SaveLinkAction.OnImageSelect(tempImage))
            }.onFailure {
                currentOnImageLoadFailed()
            }
        }
    }

    // GetContent는 시스템 사진 선택기를 사용하므로 별도의 미디어 읽기 권한이 필요 없다.
    val launchImagePicker = {
        imagePicker.launch("image/*")
    }

    val jobType = JobType.fromId(state.jobId ?: DEFAULT_JOB_ID)

    LaunchedEffect(isMemoFocused, density) {
        if (!isMemoFocused) return@LaunchedEffect

        snapshotFlow {
            Triple(
                imeInsets.getBottom(density),
                imeAnimationTargetInsets.getBottom(density),
                contentScrollState.maxValue to scrollViewportBottomInWindow,
            )
        }.collectLatest { (currentImeBottom, targetImeBottom, scrollLayout) ->
            val (measuredMaxValue, _) = scrollLayout
            val isImeShown = currentImeBottom > 0
            val isImeAnimationFinished =
                targetImeBottom <= 0 || currentImeBottom >= targetImeBottom
            val isScrollMeasured = measuredMaxValue != Int.MAX_VALUE

            if (!isImeShown || !isImeAnimationFinished || !isScrollMeasured) {
                return@collectLatest
            }

            // 하단 버튼과 내비게이션이 제거된 최종 레이아웃 좌표를 읽습니다.
            withFrameNanos { }

            val counterBottom = memoCounterBottomInWindow
            val viewportBottom = scrollViewportBottomInWindow
            if (!counterBottom.isFinite() || !viewportBottom.isFinite()) {
                return@collectLatest
            }

            // 카운터 하단과 키보드 상단 사이의 실제 차이만 스크롤에 반영합니다.
            val scrollDelta = counterBottom - viewportBottom
            if (scrollDelta > -1f && scrollDelta < 1f) {
                return@collectLatest
            }

            val targetScrollValue =
                (contentScrollState.value + scrollDelta)
                    .roundToInt()
                    .coerceIn(0, contentScrollState.maxValue)

            if (targetScrollValue != contentScrollState.value) {
                contentScrollState.scrollTo(targetScrollValue)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.white)
            .pointerInput(focusManager) {
                // 자식이 소비하지 않은 배경 탭에서만 입력 포커스를 해제합니다.
                detectTapGestures {
                    focusManager.clearFocus(force = true)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    bottom = if (shouldPrioritizeMemoAboveIme) 0.dp else 70.dp,
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.white)
                    .statusBarsPadding()
                    .padding(top = 21.dp, start = 20.dp, end = 20.dp, bottom = 22.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_back_app_curation_design_file_link_login_mypage_navigation),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(11.dp)
                        .noRippleClickable { onBack() }
                )

                Text(
                    text = "새로운 링크",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = MaterialTheme.linkuFont.font,
                    color = colors.black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        scrollViewportBottomInWindow = coordinates.boundsInWindow().bottom
                    }
                    .verticalScroll(contentScrollState)
            ) {

                Text(
                    text = "URL 링크",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.black,
                    modifier = Modifier.padding(top = 7.dp, start = 24.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 20.dp, end = 20.dp)
                        .height(52.dp)
                        .border(
                            border = SaveLinkFieldStyle.border(url.isEmpty(), colors),
                            shape = if (url.isEmpty()) SaveLinkFieldStyle.emptyShape else SaveLinkFieldStyle.shape
                        )
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (url.isEmpty()) {
                        Text(
                            text = "링크를 입력하거나 붙여넣어 주세요.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.gray[400],
                            maxLines = 1,
                        )
                    }

                    BasicTextField(
                        value = url,
                        onValueChange = { onAction(SaveLinkAction.OnUrlChange(it)) },
                        singleLine = true,
                        textStyle = SaveLinkFieldStyle.text(colors, MaterialTheme.linkuFont.font),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 17.dp, start = 24.dp, end = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "링크 제목",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.black,
                    )

                    Text(
                        text = "선택",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.blue[200],
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, start = 20.dp, end = 20.dp)
                        .heightIn(min = 50.dp)
                        .border(
                            border = SaveLinkFieldStyle.border(title.isEmpty(), colors),
                            shape = if (title.isEmpty()) SaveLinkFieldStyle.emptyShape else SaveLinkFieldStyle.shape
                        )
                        .padding(horizontal = 22.dp, vertical = 15.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (title.isEmpty()) {
                        Text(
                            text = "링크 제목을 입력해주세요.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.gray[400],
                        )
                    }

                    BasicTextField(
                        value = title,
                        onValueChange = { newTitle ->
                            if (newTitle.length <= MAX_LINK_TITLE_LENGTH) {
                                onAction(SaveLinkAction.OnTitleChange(newTitle))
                            }
                        },
                        textStyle = SaveLinkFieldStyle.text(colors, MaterialTheme.linkuFont.font),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 19.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    if (state.image != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, colors.gray[200], RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(model = state.image.file),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .noRippleClickable(onClick = launchImagePicker)
                            )

                            Image(
                                painter = painterResource(R.drawable.ic_delete_gray),
                                contentDescription = null,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 16.dp, end = 16.dp)
                                    .size(30.dp)
                                    .noRippleClickable { onAction(SaveLinkAction.OnImageDelete) }
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.gray[100])
                                .border(1.dp, colors.gray[200], RoundedCornerShape(18.dp))
                                .noRippleClickable { launchImagePicker() }
                                .padding(38.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_camera),
                                contentDescription = null,
                                modifier = Modifier.height(24.dp)
                            )

                            Text(
                                text = "사진 추가",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Light,
                                color = colors.gray[500],
                                modifier = Modifier.padding(top = 7.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 27.dp, start = 24.dp, end = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "메모",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.gray[800],
                    )

                    Text(
                        text = "선택",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.blue[200]
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 20.dp, end = 20.dp)
                        .heightIn(min = 52.dp)
                        .border(
                            border = SaveLinkFieldStyle.border(memo.isEmpty(), colors),
                            shape = SaveLinkFieldStyle.shape
                        )
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {

                    if (memo.isEmpty()) {
                        Text(
                            text = "메모할 내용을 입력해주세요.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.gray[400]
                        )
                    }

                    BasicTextField(
                        value = memo,
                        onValueChange = { if (it.length <= 200) onAction(SaveLinkAction.OnMemoChange(it)) },
                        textStyle = SaveLinkFieldStyle.text(colors, MaterialTheme.linkuFont.font),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isMemoFocused = it.isFocused }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 32.dp, top = 10.dp)
                        .onGloballyPositioned { coordinates ->
                            // 스크롤 viewport 밖에서도 클리핑되지 않은 실제 하단 좌표를 저장합니다.
                            memoCounterBottomInWindow =
                                coordinates.positionInWindow().y + coordinates.size.height
                        },
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = memo.length.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.gray[700]
                    )

                    Text(
                        text = "/200자",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.gray[400],
                        modifier = Modifier.padding(start = 1.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 25.dp, start = 24.dp, end = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "감정",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.gray[800]
                    )

                    Text(
                        text = "선택",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.blue[200]
                    )
                }

                EmotionSelect(
                    selectedEmotionId = state.selectedEmotionId,
                    onEmotionSelect = { onAction(SaveLinkAction.OnEmotionSelect(it)) }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 25.dp, start = 24.dp, end = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "상황",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.gray[800]
                    )

                    Text(
                        text = "선택",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.blue[200]
                    )
                }

                SituationSelect(
                    jobType = jobType,
                    selectedSituationId = state.selectedSituationId,
                    onSituationClick = { onAction(SaveLinkAction.OnSituationClick(it)) }
                )

                Spacer(modifier = Modifier.height(70.dp))
            }
        }

        if (!shouldPrioritizeMemoAboveIme) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(GradientButtonStyle.shape)
                        .noRippleClickable(enabled = state.isSaveButtonEnabled) {
                            onAction(SaveLinkAction.OnSaveClick)
                        }
                        .then(
                            if (state.isSaveButtonEnabled) {
                                Modifier.background(colors.maincolor)
                            } else {
                                Modifier.background(colors.gray[300])
                            }
                        )
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "저장",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.white,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        TimedCustomToastMessage(
            visible = toastMessage != null,
            toastMessage = toastMessage.orEmpty(),
            onDismiss = onToastDismiss,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 48.dp)
        )
    }
}

@Preview(name = "빈 상태", showBackground = true)
@Composable
private fun PreviewSaveLinkScreen() {
    ThemeProvider {
        SaveLinkScreen(
            state = SaveLinkState(jobId = 2L),
            onAction = { },
            toastMessage = null,
            onToastDismiss = { },
            onImageLoadFailed = { },
            onBack = { },
        )
    }
}

@Preview(name = "입력한 상태", showBackground = true)
@Composable
private fun PreviewSaveLinkScreenFilled() {
    ThemeProvider {
        SaveLinkScreen(
            state = SaveLinkState(
                url = "https://blog.naver.com/linkU/1234567890",
                title = "3일만에 오픽 AL 꿀팁",
                memo = "오픽 시험 준비시 도움이 되는 내용 정리",
                selectedEmotionId = 1L,
                jobId = 2L,
            ),
            onAction = { },
            toastMessage = null,
            onToastDismiss = { },
            onImageLoadFailed = { },
            onBack = { },
        )
    }
}

@Preview(name = "저장 중", showBackground = true)
@Composable
private fun PreviewSaveLinkScreenSaving() {
    ThemeProvider {
        SaveLinkScreen(
            state = SaveLinkState(
                url = "https://blog.naver.com/linkU/1234567890",
                jobId = 2L,
                isSaving = true,
            ),
            onAction = { },
            toastMessage = null,
            onToastDismiss = { },
            onImageLoadFailed = { },
            onBack = { },
        )
    }
}

@Preview(name = "저장 실패", showBackground = true)
@Composable
private fun PreviewSaveLinkScreenFailed() {
    ThemeProvider {
        SaveLinkScreen(
            state = SaveLinkState(url = "https://blog.naver.com/linkU/1234567890", jobId = 2L),
            onAction = { },
            toastMessage = stringResource(LinkR.string.link_save_video_not_allowed),
            onToastDismiss = { },
            onImageLoadFailed = { },
            onBack = { },
        )
    }
}
