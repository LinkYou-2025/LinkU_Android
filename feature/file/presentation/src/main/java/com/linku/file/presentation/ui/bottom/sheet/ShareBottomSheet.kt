package com.linku.file.presentation.ui.bottom.sheet

import android.content.ClipData
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.core.designsystem.R as DesignR
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.FileSheetStyle
import com.linku.core.designsystem.preset.OverlayScrim
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.component.OuterShadowResourceImage
import com.linku.core.designsystem.component.TimedCustomToastMessage
import com.linku.file.presentation.R
import com.linku.file.presentation.viewmodel.state.ShareFolderTreeStatus
import com.linku.file.presentation.viewmodel.state.ShareLinkState
import com.linku.file.presentation.viewmodel.state.ShareSheetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Figma 전체 화면 기준 시트 상단 좌표입니다. 시트 높이는 런타임 창 높이에서 이 값을 뺍니다. */
private val MainSheetTop = 67.dp
private val SelectSheetTop = 317.dp
private val ActionBottomSpacing = 10.dp
private val MainContentBottomReservation = 130.dp
private val SelectContentBottomReservation = 60.dp
private val SelectedFolderFooterVisibleHeight = 160.dp
private val FigmaSystemNavigationOverlayHeight = 60.dp

private enum class ScreenState {
    Main,
    Select,
}

/**
 * 공유 대상 탐색 중인 선택 깊이입니다.
 *
 * [Category]와 [Folder]는 서로 독립적인 상태입니다. 이를 상속 관계로 만들면 `when` 분기에서
 * 폴더 선택이 카테고리 선택으로 먼저 처리되어 전체 경로가 사라질 수 있습니다.
 */
private sealed interface SelectDepth {
    data object None : SelectDepth

    data class Category(
        val category: FolderSimpleInfo,
    ) : SelectDepth

    data class Folder(
        val category: FolderSimpleInfo,
        val folder: FolderSimpleInfo,
    ) : SelectDepth
}

/**
 * 공유할 폴더를 고르고 공유 링크를 만들어 복사하거나 다른 앱으로 보내는 바텀시트입니다.
 *
 * 폴더 선택 단계와 복사 완료 안내는 시트를 닫으면 사라져도 되므로 여기서 기억합니다.
 *
 * @param state 폴더 트리와 공유 링크의 상태
 * @param onFolderTreeRetry 폴더 트리를 다시 불러오는 콜백
 * @param onFolderChange 공유할 폴더가 바뀔 때 호출되는 콜백. 같은 폴더를 다시 고르면 호출하지 않음
 * @param onLinkCreate 공유 링크 생성 콜백. 선택한 하위 폴더의 ID를 전달함
 * @param onLinkFailureDismiss 링크 생성 실패 안내가 닫힐 때 호출되는 콜백
 * @param onDismissRequest 시트를 닫는 콜백
 * @param modifier 레이아웃 수정을 위한 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareBottomSheet(
    state: ShareSheetState,
    onFolderTreeRetry: () -> Unit,
    onFolderChange: () -> Unit,
    onLinkCreate: (folderId: Long) -> Unit,
    onLinkFailureDismiss: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.linkuColors
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var screenState by remember { mutableStateOf(ScreenState.Main) }
    var selectedDepth by remember { mutableStateOf<SelectDepth>(SelectDepth.None) }
    var isCopyCompletedVisible by remember { mutableStateOf(false) }
    var isOpeningSystemShare by remember { mutableStateOf(false) }

    val sheetTop = when (screenState) {
        ScreenState.Main -> MainSheetTop
        ScreenState.Select -> SelectSheetTop
    }
    val feedbackMessage = when {
        state.link == ShareLinkState.Failed ->
            stringResource(R.string.share_bottom_sheet_generation_failed)
        isCopyCompletedVisible -> stringResource(R.string.share_bottom_sheet_copy_completed)
        else -> null
    }
    val chooserTitle = stringResource(R.string.share_bottom_sheet_chooser_title)
    val shareLaunchFailedMessage = stringResource(R.string.share_link_create_failed)

    ModalBottomSheet(
        // 시트 외곽 그림자는 내부 드래그 위치를 따라가지 않고 Dialog 원점에 남을 수 있습니다.
        modifier = modifier
            .fillMaxWidth(),
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetGesturesEnabled = !isOpeningSystemShare,
        shape = FileSheetStyle.shape,
        containerColor = colors.white,
        tonalElevation = 0.dp,
        scrimColor = OverlayScrim,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val bottomSystemInset = with(density) {
                WindowInsets.tappableElement.getBottom(this).toDp()
            }
            val resolvedSheetHeight = (maxHeight - sheetTop).coerceAtLeast(0.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(resolvedSheetHeight),
            ) {
                when (screenState) {
                    ScreenState.Main -> ShareBottomSheetMainScreen(
                        modifier = Modifier.fillMaxSize(),
                        colors = colors,
                        selectedDepth = selectedDepth,
                        state = state,
                        bottomSystemInset = bottomSystemInset,
                        onMenuClick = {
                            // 폴더 트리가 없으면 메뉴가 다시 불러오기 버튼을 대신함
                            if (state.folderTreeStatus == ShareFolderTreeStatus.Failed) {
                                onFolderTreeRetry()
                            } else {
                                isCopyCompletedVisible = false
                                screenState = ScreenState.Select
                            }
                        },
                        onGenerateClick = {
                            (selectedDepth as? SelectDepth.Folder)?.let { selected ->
                                onLinkCreate(selected.folder.folderId)
                            }
                        },
                        onCopyClick = copy@{
                            val link = (state.link as? ShareLinkState.Created)?.link
                                ?: return@copy
                            clipboard.nativeClipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    context.getString(R.string.share_bottom_sheet_clipboard_label),
                                    link,
                                ),
                            )
                            // Android 13부터는 시스템이 복사 완료를 직접 알림
                            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                                isCopyCompletedVisible = true
                            }
                        },
                        onShareClick = share@{
                            val link = (state.link as? ShareLinkState.Created)?.link
                                ?: return@share
                            if (isOpeningSystemShare) return@share

                            isOpeningSystemShare = true
                            scope.launch {
                                try {
                                    sheetState.hide()
                                    onDismissRequest()
                                    context.startActivity(createShareChooserIntent(link, chooserTitle))
                                } catch (cancellation: CancellationException) {
                                    throw cancellation
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        shareLaunchFailedMessage,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } finally {
                                    isOpeningSystemShare = false
                                }
                            }
                        },
                    )

                    ScreenState.Select -> SelectFolderToShareScreen(
                        modifier = Modifier.fillMaxSize(),
                        colors = colors,
                        committedDepth = selectedDepth,
                        categories = state.folderTree,
                        bottomSystemInset = bottomSystemInset,
                        onCancel = { screenState = ScreenState.Main },
                        onApply = { appliedFolder ->
                            if (appliedFolder != selectedDepth) onFolderChange()
                            selectedDepth = appliedFolder
                            screenState = ScreenState.Main
                        },
                    )
                }

                TimedCustomToastMessage(
                    visible = feedbackMessage != null,
                    toastMessage = feedbackMessage.orEmpty(),
                    onDismiss = {
                        isCopyCompletedVisible = false
                        if (state.link == ShareLinkState.Failed) onLinkFailureDismiss()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 27.dp)
                        .dropShadow(
                            shape = FileSheetStyle.feedbackShape,
                            shadow = FileSheetStyle.feedbackShadow,
                        ),
                )
            }
        }
    }
}

/**
 * 공유할 폴더와 만든 링크를 보여 주는 시트의 첫 단계입니다.
 *
 * @param modifier 레이아웃 수정을 위한 Modifier
 * @param colors 시트에 사용할 테마 색상
 * @param selectedDepth 공유하려고 선택한 폴더
 * @param state 폴더 트리와 공유 링크의 상태
 * @param bottomSystemInset 시스템 내비게이션 버튼에 가려지는 높이
 * @param onMenuClick 폴더 선택 메뉴 클릭 콜백. 폴더 트리를 불러오지 못했으면 다시 불러오기로 쓰임
 * @param onGenerateClick 공유 링크 생성 버튼 클릭 콜백
 * @param onCopyClick 링크 복사 버튼 클릭 콜백
 * @param onShareClick 링크 공유 버튼 클릭 콜백
 */
@Composable
private fun ShareBottomSheetMainScreen(
    modifier: Modifier,
    colors: ThemeColorScheme,
    selectedDepth: SelectDepth,
    state: ShareSheetState,
    bottomSystemInset: Dp,
    onMenuClick: () -> Unit,
    onGenerateClick: () -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    val hasFailedFolderTree = state.folderTreeStatus == ShareFolderTreeStatus.Failed
    val hasLoadedFolderTree = state.folderTreeStatus == ShareFolderTreeStatus.Loaded
    val isFolderSelected = selectedDepth is SelectDepth.Folder
    val contentTop = if (isFolderSelected) 84.dp else 99.dp

    Box(modifier = modifier) {
        SheetHandle(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 17.dp),
            colors = colors,
        )

        Text(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 38.dp),
            text = stringResource(R.string.share_bottom_sheet_title),
            color = colors.black,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp)
                .padding(
                    top = contentTop,
                    bottom = if (isFolderSelected) {
                        MainContentBottomReservation + bottomSystemInset
                    } else {
                        20.dp
                    },
                )
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FolderStructure(
                modifier = Modifier.size(width = 174.dp, height = 154.041.dp),
                colors = colors,
            )

            Spacer(modifier = Modifier.height(29.959.dp))

            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp),
                text = stringResource(R.string.share_bottom_sheet_folder_name),
                color = colors.black,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(modifier = Modifier.height(4.dp))

            ShareFolderMenu(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = colors,
                selectedDepth = selectedDepth,
                showNoShareableFolder = hasLoadedFolderTree && !state.hasShareableFolder,
                showFolderTreeFailure = hasFailedFolderTree,
                showArrow = state.hasShareableFolder || hasFailedFolderTree,
                // 링크를 만드는 중이거나 실패 안내가 보이는 동안에는 폴더를 바꾸지 않음
                enabled = hasFailedFolderTree || (
                    hasLoadedFolderTree && state.hasShareableFolder &&
                        state.link != ShareLinkState.Creating &&
                        state.link != ShareLinkState.Failed
                    ),
                onClick = onMenuClick,
            )

            if (isFolderSelected && state.link != ShareLinkState.None) {
                Spacer(modifier = Modifier.height(10.dp))
                ShareLink(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = colors,
                    link = state.link,
                )
            }
        }

        if (isFolderSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = ActionBottomSpacing + bottomSystemInset,
                    ),
            ) {
                when (state.link) {
                    ShareLinkState.None -> LinkGenerationButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = colors,
                        enabled = true,
                        onClick = onGenerateClick,
                    )

                    ShareLinkState.Creating,
                    ShareLinkState.Failed,
                    -> LinkGenerationButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = colors,
                        enabled = false,
                        onClick = onGenerateClick,
                    )

                    is ShareLinkState.Created -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LinkCopyButton(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = colors,
                            onCopy = onCopyClick,
                        )
                        LinkShareButton(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = colors,
                            onShare = onShareClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectFolderToShareScreen(
    modifier: Modifier,
    colors: ThemeColorScheme,
    committedDepth: SelectDepth,
    categories: List<FolderSimpleInfo>,
    bottomSystemInset: Dp,
    onCancel: () -> Unit,
    onApply: (SelectDepth.Folder) -> Unit,
) {
    var draftDepth by remember(committedDepth) { mutableStateOf(committedDepth) }
    val shareableCategories = remember(categories) {
        categories.filter { it.children.isNotEmpty() }
    }

    LaunchedEffect(shareableCategories) {
        draftDepth = when (val currentDraft = draftDepth) {
            SelectDepth.None -> SelectDepth.None
            is SelectDepth.Category -> {
                shareableCategories.firstOrNull {
                    it.folderId == currentDraft.category.folderId
                }?.let { SelectDepth.Category(it) } ?: SelectDepth.None
            }

            is SelectDepth.Folder -> {
                val currentCategory = shareableCategories.firstOrNull {
                    it.folderId == currentDraft.category.folderId
                }
                val currentFolder = currentCategory?.children?.firstOrNull {
                    it.folderId == currentDraft.folder.folderId
                }
                when {
                    currentCategory == null -> SelectDepth.None
                    currentFolder == null -> SelectDepth.Category(currentCategory)
                    else -> SelectDepth.Folder(currentCategory, currentFolder)
                }
            }
        }
    }
    val selectedCategory = when (val depth = draftDepth) {
        is SelectDepth.Category -> depth.category
        is SelectDepth.Folder -> depth.category
        SelectDepth.None -> null
    }
    val selectedFolder = (draftDepth as? SelectDepth.Folder)?.folder
    val selectedFolderDepth = draftDepth as? SelectDepth.Folder

    Box(modifier = modifier) {
        SheetHandle(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 17.dp),
            colors = colors,
        )

        Text(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 38.dp),
            text = stringResource(R.string.share_bottom_sheet_select_title),
            color = colors.black,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(
                    top = 84.dp,
                    bottom = if (selectedFolderDepth == null) {
                        SelectContentBottomReservation + bottomSystemInset
                    } else {
                        SelectedFolderFooterVisibleHeight + bottomSystemInset
                    },
                ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(
                    items = shareableCategories,
                    key = { it.folderId },
                ) { category ->
                    val isSelected = selectedCategory?.folderId == category.folderId
                    CategorySelectionRow(
                        modifier = Modifier.fillMaxWidth(),
                        colors = colors,
                        category = category,
                        selected = isSelected,
                        onClick = {
                            draftDepth = if (isSelected) {
                                SelectDepth.None
                            } else {
                                SelectDepth.Category(category)
                            }
                        },
                    )
                }
            }

            if (selectedCategory == null) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(
                        items = selectedCategory.children,
                        key = { it.folderId },
                    ) { folder ->
                        val isSelected = selectedFolder?.folderId == folder.folderId
                        FolderSelectionRow(
                            modifier = Modifier.fillMaxWidth(),
                            colors = colors,
                            folder = folder,
                            selected = isSelected,
                            onClick = {
                                draftDepth = if (isSelected) {
                                    SelectDepth.Category(selectedCategory)
                                } else {
                                    SelectDepth.Folder(selectedCategory, folder)
                                }
                            },
                        )
                    }
                }
            }
        }

        if (selectedFolderDepth == null) {
            SelectActionButtons(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = ActionBottomSpacing + bottomSystemInset,
                    ),
                colors = colors,
                applyEnabled = false,
                onCancel = onCancel,
                onApply = {},
            )
        } else {
            SelectedFolderFooter(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(SelectedFolderFooterVisibleHeight + bottomSystemInset),
                colors = colors,
                selectedFolder = selectedFolderDepth.folder,
                onRemove = {
                    draftDepth = SelectDepth.Category(selectedFolderDepth.category)
                },
                onCancel = onCancel,
                onApply = { onApply(selectedFolderDepth) },
            )
        }
    }
}

@Composable
private fun SheetHandle(
    modifier: Modifier,
    colors: ThemeColorScheme,
) {
    Box(
        modifier = modifier
            .size(width = 40.dp, height = 4.dp)
            .background(
                color = colors.gray[300],
                shape = RoundedCornerShape(2.dp),
            ),
    )
}

@Composable
private fun FolderStructure(
    modifier: Modifier,
    colors: ThemeColorScheme,
) {
    Box(modifier = modifier) {
        Image(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            painter = painterResource(DesignR.drawable.img_shared_bottom_sheet_folder_background),
            contentDescription = stringResource(
                R.string.share_bottom_sheet_folder_background_description,
            ),
        )

        OuterShadowResourceImage(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            resId = DesignR.drawable.img_shared_bottom_sheet_folder_mask,
            contentDescription = stringResource(
                R.string.share_bottom_sheet_folder_front_description,
            ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.42.dp, bottom = 18.93.dp),
            horizontalArrangement = Arrangement.spacedBy(7.87.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.706.dp)
                    .background(colors.gray[400], CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(width = 58.dp, height = 21.dp)
                    .background(colors.gray[300], RoundedCornerShape(8.dp)),
            )
        }
    }
}

@Composable
private fun ShareFolderMenu(
    modifier: Modifier,
    colors: ThemeColorScheme,
    selectedDepth: SelectDepth,
    showNoShareableFolder: Boolean,
    showFolderTreeFailure: Boolean,
    showArrow: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .border(width = 1.dp, color = colors.gray[200], shape = FileSheetStyle.controlShape)
            .noRippleClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (selectedDepth) {
            SelectDepth.None -> Text(
                modifier = Modifier.weight(1f),
                text = stringResource(
                    when {
                        showFolderTreeFailure -> {
                            R.string.share_bottom_sheet_folder_load_failed
                        }

                        showNoShareableFolder -> {
                            R.string.share_bottom_sheet_no_shareable_folder
                        }

                        else -> R.string.share_bottom_sheet_folder_placeholder
                    },
                ),
                color = colors.gray[400],
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            is SelectDepth.Category -> Text(
                modifier = Modifier.weight(1f),
                text = selectedDepth.category.folderName,
                color = colors.black,
                fontSize = 14.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            is SelectDepth.Folder -> Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = selectedDepth.category.folderName,
                    color = colors.gray[600],
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Image(
                    modifier = Modifier.size(width = 5.dp, height = 10.dp),
                    painter = painterResource(DesignR.drawable.img_right_arrow),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.gray[600]),
                )
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = selectedDepth.folder.folderName,
                    color = colors.black,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (showArrow) {
            Image(
                modifier = Modifier.size(width = 7.dp, height = 13.171.dp),
                painter = painterResource(DesignR.drawable.img_right_arrow),
                contentDescription = stringResource(
                    R.string.share_bottom_sheet_open_selection_description,
                ),
                colorFilter = ColorFilter.tint(colors.gray[600]),
            )
        }
    }
}

/**
 * 만든 공유 링크를 보여 주는 칸입니다. 만드는 중이거나 실패했으면 자리표시자를 보여 줍니다.
 *
 * @param modifier 레이아웃 수정을 위한 Modifier
 * @param colors 시트에 사용할 테마 색상
 * @param link 공유 링크의 생성 상태
 */
@Composable
private fun ShareLink(
    modifier: Modifier,
    colors: ThemeColorScheme,
    link: ShareLinkState,
) {
    Box(
        modifier = modifier
            .background(colors.gray[100], FileSheetStyle.controlShape)
            .border(width = 1.dp, color = colors.gray[200], shape = FileSheetStyle.controlShape),
        contentAlignment = Alignment.Center,
    ) {
        when (link) {
            is ShareLinkState.Created -> Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                text = link.link,
                color = colors.black,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            ShareLinkState.Creating,
            ShareLinkState.Failed,
            -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(21.dp)
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        brush = FileSheetStyle.linkPlaceholder(colors),
                    ),
            )

            ShareLinkState.None -> Unit
        }
    }
}

@Composable
private fun LinkGenerationButton(
    modifier: Modifier,
    colors: ThemeColorScheme,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .background(
                brush = FileSheetStyle.shareButtonBrush(enabled, colors),
                shape = FileSheetStyle.controlShape,
            )
            .noRippleClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.share_bottom_sheet_generate_link),
            color = colors.white,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LinkCopyButton(
    modifier: Modifier,
    colors: ThemeColorScheme,
    onCopy: () -> Unit,
) {
    Row(
        modifier = modifier
            .border(width = 1.dp, color = colors.gray[300], shape = FileSheetStyle.controlShape)
            .noRippleClickable(role = Role.Button, onClick = onCopy),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            modifier = Modifier.size(19.dp),
            painter = painterResource(DesignR.drawable.icon_copy),
            contentDescription = stringResource(
                R.string.share_bottom_sheet_copy_icon_description,
            ),
            colorFilter = ColorFilter.tint(colors.gray[800]),
        )
        Text(
            text = stringResource(R.string.share_bottom_sheet_copy_link),
            color = colors.gray[800],
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun LinkShareButton(
    modifier: Modifier,
    colors: ThemeColorScheme,
    onShare: () -> Unit,
) {
    Row(
        modifier = modifier
            .background(colors.maincolor, FileSheetStyle.controlShape)
            .noRippleClickable(role = Role.Button, onClick = onShare),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            modifier = Modifier.size(19.dp),
            painter = painterResource(DesignR.drawable.icon_share),
            contentDescription = stringResource(
                R.string.share_bottom_sheet_share_icon_description,
            ),
            colorFilter = ColorFilter.tint(colors.white),
        )
        Text(
            text = stringResource(R.string.share_bottom_sheet_share_link),
            color = colors.white,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CategorySelectionRow(
    modifier: Modifier,
    colors: ThemeColorScheme,
    category: FolderSimpleInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .background(
                color = if (selected) colors.gray[100] else Color.Transparent,
                shape = RoundedCornerShape(16.dp),
            )
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = category.folderName,
            color = if (selected) colors.gray[800] else colors.gray[600],
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FolderSelectionRow(
    modifier: Modifier,
    colors: ThemeColorScheme,
    folder: FolderSimpleInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(width = 17.dp, height = 13.dp),
            painter = painterResource(DesignR.drawable.ic_shared_bottom_sheet_folder_select),
            contentDescription = stringResource(
                R.string.share_bottom_sheet_folder_selection_description,
            ),
            tint = if (selected) colors.blue[200] else colors.gray[400],
        )
        Text(
            modifier = Modifier.weight(1f),
            text = folder.folderName,
            color = if (selected) colors.gray[800] else colors.gray[600],
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SelectedFolderFooter(
    modifier: Modifier,
    colors: ThemeColorScheme,
    selectedFolder: FolderSimpleInfo,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit,
) {
    Box(
        modifier = modifier
            .dropShadow(
                shape = RectangleShape,
                shadow = FileSheetStyle.footerShadow,
            )
            .background(colors.white),
    ) {
        Text(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 22.dp, top = 20.dp),
            text = stringResource(R.string.share_bottom_sheet_selected_folder),
            color = colors.black,
            fontSize = 13.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Normal,
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 20.dp, top = 47.dp, end = 20.dp)
                .widthIn(max = 372.dp)
                .height(38.dp)
                .background(colors.gray[100], RoundedCornerShape(16.dp))
                .padding(horizontal = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = selectedFolder.folderName,
                color = colors.gray[800],
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Image(
                modifier = Modifier
                    .size(10.dp)
                    .noRippleClickable(onClick = onRemove),
                painter = painterResource(DesignR.drawable.ic_recent_search_x),
                contentDescription = stringResource(
                    R.string.share_bottom_sheet_remove_selection_description,
                ),
            )
        }

        SelectActionButtons(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 100.dp),
            colors = colors,
            applyEnabled = true,
            onCancel = onCancel,
            onApply = onApply,
        )
    }
}

@Composable
private fun SelectActionButtons(
    modifier: Modifier,
    colors: ThemeColorScheme,
    applyEnabled: Boolean,
    onCancel: () -> Unit,
    onApply: () -> Unit,
) {
    Row(
        modifier = modifier.height(50.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(colors.white, FileSheetStyle.controlShape)
                .border(width = 1.dp, color = colors.gray[300], shape = FileSheetStyle.controlShape)
                .noRippleClickable(role = Role.Button, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.share_bottom_sheet_cancel),
                color = colors.gray[800],
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(
                    brush = FileSheetStyle.shareButtonBrush(applyEnabled, colors),
                    shape = FileSheetStyle.controlShape,
                )
                .noRippleClickable(
                    enabled = applyEnabled,
                    role = Role.Button,
                    onClick = onApply,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.share_bottom_sheet_apply),
                color = colors.white,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** 현재 링크를 Android Sharesheet에 전달하는 chooser intent를 만듭니다. */
private fun createShareChooserIntent(
    link: String,
    chooserTitle: String,
): Intent {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, link)
        type = "text/plain"
    }
    return Intent.createChooser(sendIntent, chooserTitle)
}

private fun previewFolderTree(): List<FolderSimpleInfo> {
    val folder = FolderSimpleInfo(
        folderId = 2,
        folderName = "K-pop",
        parentFolderId = 1,
        isBookmarked = false,
    )
    return listOf(
        FolderSimpleInfo(
            folderId = 1,
            folderName = "트렌드",
            parentFolderId = 0,
            isBookmarked = false,
            children = listOf(folder),
        ),
    )
}

@Composable
private fun ShareBottomSheetMainPreviewContent(
    selectedDepth: SelectDepth = SelectDepth.None,
    folderTree: List<FolderSimpleInfo> = previewFolderTree(),
    folderTreeStatus: ShareFolderTreeStatus = ShareFolderTreeStatus.Loaded,
    link: ShareLinkState = ShareLinkState.None,
) {
    ThemeProvider {
        ShareBottomSheetMainScreen(
            modifier = Modifier.fillMaxSize(),
            colors = MaterialTheme.linkuColors,
            selectedDepth = selectedDepth,
            state = ShareSheetState(folderTree, folderTreeStatus, link),
            bottomSystemInset = FigmaSystemNavigationOverlayHeight,
            onMenuClick = {},
            onGenerateClick = {},
            onCopyClick = {},
            onShareClick = {},
        )
    }
}

@Composable
private fun SelectFolderToSharePreviewContent(committedDepth: SelectDepth) {
    val folderTree = previewFolderTree()
    ThemeProvider {
        SelectFolderToShareScreen(
            modifier = Modifier.fillMaxSize(),
            colors = MaterialTheme.linkuColors,
            committedDepth = committedDepth,
            categories = folderTree,
            bottomSystemInset = FigmaSystemNavigationOverlayHeight,
            onCancel = {},
            onApply = {},
        )
    }
}

@Preview(name = "18134:4082 Main None Before", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainNonePreview() {
    ShareBottomSheetMainPreviewContent()
}

@Preview(name = "18134:4248 Main Empty", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainEmptyPreview() {
    ShareBottomSheetMainPreviewContent(
        folderTree = previewFolderTree().map { it.copy(children = emptyList()) },
    )
}

@Preview(name = "폴더 목록 불러오는 중", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainFolderTreeLoadingPreview() {
    ShareBottomSheetMainPreviewContent(
        folderTree = emptyList(),
        folderTreeStatus = ShareFolderTreeStatus.Loading,
    )
}

@Preview(name = "폴더 목록 조회 실패", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainFolderTreeFailedPreview() {
    ShareBottomSheetMainPreviewContent(
        folderTree = emptyList(),
        folderTreeStatus = ShareFolderTreeStatus.Failed,
    )
}

@Preview(name = "18134:8186 Main Folder Before", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainBeforePreview() {
    val category = previewFolderTree().first()
    ShareBottomSheetMainPreviewContent(
        selectedDepth = SelectDepth.Folder(category, category.children.first()),
    )
}

@Preview(name = "18134:8357 Main Folder Loading", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainLoadingPreview() {
    val category = previewFolderTree().first()
    ShareBottomSheetMainPreviewContent(
        selectedDepth = SelectDepth.Folder(category, category.children.first()),
        link = ShareLinkState.Creating,
    )
}

@Preview(name = "18134:8530 Main Folder Done", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainDonePreview() {
    val category = previewFolderTree().first()
    ShareBottomSheetMainPreviewContent(
        selectedDepth = SelectDepth.Folder(category, category.children.first()),
        link = ShareLinkState.Created(
            "https://linku.example/open?token=very-long-share-token",
        ),
    )
}

@Preview(name = "18134:7256 Main Folder Error", widthDp = 412, heightDp = 850)
@Composable
private fun ShareBottomSheetMainErrorPreview() {
    val category = previewFolderTree().first()
    ShareBottomSheetMainPreviewContent(
        selectedDepth = SelectDepth.Folder(category, category.children.first()),
        link = ShareLinkState.Failed,
    )
}

@Preview(name = "18134:7608 Select None", widthDp = 412, heightDp = 600)
@Composable
private fun SelectFolderToShareNonePreview() {
    SelectFolderToSharePreviewContent(committedDepth = SelectDepth.None)
}

@Preview(name = "18134:7784 Select Category", widthDp = 412, heightDp = 600)
@Composable
private fun SelectFolderToShareCategoryPreview() {
    val category = previewFolderTree().first()
    SelectFolderToSharePreviewContent(committedDepth = SelectDepth.Category(category))
}

@Preview(name = "18134:7981 Select Folder", widthDp = 412, heightDp = 600)
@Composable
private fun SelectFolderToShareFolderPreview() {
    val category = previewFolderTree().first()
    SelectFolderToSharePreviewContent(
        committedDepth = SelectDepth.Folder(category, category.children.first()),
    )
}
