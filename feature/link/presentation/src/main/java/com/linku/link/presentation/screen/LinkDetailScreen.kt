package com.linku.link.presentation.screen

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.core.presentation.util.toImageUrl
import com.linku.core.designsystem.R
import com.linku.core.designsystem.component.TimedCustomToastMessage
import com.linku.core.domain.model.link.EmotionType
import com.linku.core.domain.model.link.JobType
import com.linku.core.domain.model.link.Situation
import com.linku.core.domain.model.link.SituationOptions
import com.linku.core.designsystem.component.GradientButtonStyle
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.link.LinkEditStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont
import com.linku.link.presentation.R as LinkR
import com.linku.link.presentation.component.AIArticleModal
import com.linku.link.presentation.component.DeleteLinkModal
import com.linku.link.presentation.component.DiscardLinkEditModal
import com.linku.link.presentation.component.LinkCategoryOption
import com.linku.link.presentation.component.LinkDetailMenu
import com.linku.link.presentation.component.LinkDetailCategoryDropdown
import com.linku.link.presentation.component.LinkDetailCustomDropdown
import com.linku.link.presentation.component.LinkDetailEmotionDropdown
import com.linku.link.presentation.component.LinkDetailSituationDropdown
import com.linku.link.presentation.component.LinkDetailTopBar
import com.linku.link.presentation.viewmodel.LinkDetailEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import timber.log.Timber

private enum class LinkDetailDropdownType {
    CATEGORY,
    EMOTION,
    SITUATION
}

private const val MAX_MEMO_LENGTH = 200

/** 지원되는 각 직업에 정의된 상황 후보 개수입니다. */
private const val EXPECTED_SITUATION_OPTION_COUNT = 8

/**
 * 링크 상세 수정에서 현재 직업으로 새롭게 선택할 수 있는 상황 목록을 반환합니다.
 *
 * @param jobId 현재 로그인 사용자의 직업 ID입니다.
 * @return 지원되는 직업이면 해당 직업의 상황 목록, 미확인·미지원 직업이면 빈 목록입니다.
 */
internal fun linkDetailSituationOptions(jobId: Long?): List<Situation> {
    val matchedJob = JobType.entries.firstOrNull { jobType -> jobType.id == jobId }
        ?: return emptyList()

    return SituationOptions.situationsFor(matchedJob.id)
}

/**
 * 링크에 저장된 상황 ID를 직업 변경 여부와 무관하게 표시 모델로 변환합니다.
 *
 * @param situationId 서버에서 받은 기존 상황 ID입니다.
 * @return ID와 일치하는 상황이며, 값이 없거나 지원하지 않으면 `null`입니다.
 */
internal fun linkDetailSituation(situationId: Long?): Situation? {
    return SituationOptions.allSituations.firstOrNull { situation ->
        situation.id.value == situationId
    }
}

/**
 * 링크 상세 편집에서 사용자가 명시적으로 변경한 상황 ID만 추출합니다.
 *
 * @param selectedSituationId 현재 화면에 선택된 상황 ID입니다.
 * @param baselineSituationId 편집 진입 시 화면에 표시된 기존 상황 ID입니다.
 * @return 기존 값과 다를 때만 PATCH 후보 ID를 반환하며, 변경하지 않았으면 `null`입니다.
 */
internal fun linkDetailSituationIdToUpdate(
    selectedSituationId: Long?,
    baselineSituationId: Long?,
): Long? = if (selectedSituationId == baselineSituationId) null else selectedSituationId

/**
 * 현재 상황 초안이 최신 직업 상황 후보로 안전하게 저장 가능한지 확인합니다.
 *
 * 기존 상황을 변경하지 않았다면 과거 직업의 상황이어도 다른 필드 수정을 허용합니다. 상황을
 * 변경한 경우에는 최신 직업 조회가 준비됐고 선택값이 현재 직업 후보에 포함돼야 합니다.
 *
 * @param selectedSituationId 현재 화면에 선택된 상황 ID입니다.
 * @param baselineSituationId 편집 진입 시 화면에 표시된 기존 상황 ID입니다.
 * @param isSituationSelectionReady 현재 직업 상황 후보를 신뢰할 수 있는지 여부입니다.
 * @param situationOptions 현재 직업에 속한 상황 후보 목록입니다.
 */
internal fun isLinkDetailSituationChangeValid(
    selectedSituationId: Long?,
    baselineSituationId: Long?,
    isSituationSelectionReady: Boolean,
    situationOptions: List<Situation>,
): Boolean {
    if (selectedSituationId == baselineSituationId) return true

    return isSituationSelectionReady && situationOptions.any { situation ->
        situation.id.value == selectedSituationId
    }
}

/**
 * 직업 조회가 성공한 뒤 현재 직업과 맞지 않는 편집 중 상황 초안을 복원할지 판단합니다.
 *
 * 조회 중에는 일시적으로 후보가 비어도 사용자가 고른 값을 보존하고 저장만 차단합니다. 편집
 * 기준이 확정된 상태에서 최신 조회가 성공했고 선택값이 후보에 없을 때만 복원합니다.
 *
 * @param isEditMode 현재 링크를 편집 중인지 여부입니다.
 * @param isEditBaselineCaptured 편집 진입 시 기존 상황을 기준값으로 저장했는지 여부입니다.
 * @param selectedSituationId 현재 화면에 선택된 상황 ID입니다.
 * @param baselineSituationId 편집 진입 시 저장한 기존 상황 ID입니다.
 * @param isSituationSelectionReady 최신 직업 상황 후보 조회가 성공했는지 여부입니다.
 * @param situationOptions 현재 직업에 속한 상황 후보 목록입니다.
 */
internal fun shouldResetLinkDetailSituationDraft(
    isEditMode: Boolean,
    isEditBaselineCaptured: Boolean,
    selectedSituationId: Long?,
    baselineSituationId: Long?,
    isSituationSelectionReady: Boolean,
    situationOptions: List<Situation>,
): Boolean =
    isEditMode &&
        isEditBaselineCaptured &&
        isSituationSelectionReady &&
        selectedSituationId != baselineSituationId &&
        !isLinkDetailSituationChangeValid(
            selectedSituationId = selectedSituationId,
            baselineSituationId = baselineSituationId,
            isSituationSelectionReady = isSituationSelectionReady,
            situationOptions = situationOptions,
        )

/**
 * 윈도우 기준 칩 영역을 링크 상세 화면 기준 드롭다운 시작 좌표로 변환합니다.
 *
 * @param screenBoundsInWindow 링크 상세 화면 컨테이너의 윈도우 기준 영역입니다.
 * @param chipBoundsInWindow 드롭다운과 연결된 칩의 윈도우 기준 영역입니다.
 * @param verticalGapPx 칩 하단과 드롭다운 상단 사이의 세로 간격입니다.
 * @return 화면 컨테이너 기준 드롭다운 좌표이며, 좌표 측정 전에는 `null`입니다.
 */
private fun calculateDropdownOffset(
    screenBoundsInWindow: Rect?,
    chipBoundsInWindow: Rect?,
    verticalGapPx: Float,
): IntOffset? {
    val screenBounds = screenBoundsInWindow ?: return null
    val chipBounds = chipBoundsInWindow ?: return null

    return IntOffset(
        x = (chipBounds.left - screenBounds.left).roundToInt(),
        y = (chipBounds.bottom - screenBounds.top + verticalGapPx).roundToInt(),
    )
}

/**
 * 상황 드롭다운의 오른쪽 끝을 상황 칩의 오른쪽 끝에 맞추는 좌표를 계산합니다.
 *
 * 드롭다운은 화면 컨테이너의 오른쪽 위를 기준으로 배치되므로, 가로 좌표는 화면 오른쪽과
 * 칩 오른쪽 사이의 차이를 사용합니다. 세로 좌표는 다른 드롭다운과 동일하게 칩 하단에서
 * 지정된 간격만큼 떨어진 위치를 사용합니다.
 *
 * @param screenBoundsInWindow 링크 상세 화면 컨테이너의 윈도우 기준 영역입니다.
 * @param chipBoundsInWindow 상황 칩의 윈도우 기준 영역입니다.
 * @param verticalGapPx 상황 칩 하단과 드롭다운 상단 사이의 세로 간격입니다.
 * @return 화면 오른쪽 위 기준 드롭다운 좌표이며, 좌표 측정 전에는 `null`입니다.
 */
private fun calculateEndAlignedDropdownOffset(
    screenBoundsInWindow: Rect?,
    chipBoundsInWindow: Rect?,
    verticalGapPx: Float,
): IntOffset? {
    val screenBounds = screenBoundsInWindow ?: return null
    val chipBounds = chipBoundsInWindow ?: return null

    return IntOffset(
        x = (chipBounds.right - screenBounds.right).roundToInt(),
        y = (chipBounds.bottom - screenBounds.top + verticalGapPx).roundToInt(),
    )
}

/**
 * 저장된 링크의 상세 정보를 표시하고 편집·삭제·공유 및 AI 요약 요청을 처리합니다.
 *
 * @param userLinkuId 표시할 사용자 링크 ID
 * @param linkTitle 링크 제목
 * @param categoryId 분류된 카테고리 ID. 분류되지 않았으면 `null`
 * @param emotion 저장된 감정의 이름
 * @param situationId 저장된 상황 ID. 고르지 않았으면 `null`
 * @param jobId 현재 로그인 사용자의 직업 ID입니다. 직업을 확인하지 못한 동안에는 잘못된
 * 상황 후보를 대신 표시하지 않도록 상황 드롭다운을 비활성 상태로 유지합니다.
 * @param linkUrl 원본 링크의 URL
 * @param imageUrl 저장된 대표 이미지의 URL. 없으면 `null`이나 빈 문자열
 * @param selectedImageUri 편집하며 새로 고른 이미지. 고르지 않았으면 `null`
 * @param memo 저장된 메모. 없으면 빈 문자열
 * @param tags 표시할 태그 목록
 * @param aiSummary AI 요약. 아직 없으면 빈 문자열
 * @param isAiArticleLoading AI 요약을 요청하는 중인지 여부
 * @param aiArticleErrorMessage AI 요약에 실패해 안내할 문구. 안내할 오류가 없으면 `null`
 * @param categoryOptions 편집할 때 고를 수 있는 카테고리 목록
 * @param onBack 이전 화면으로 돌아가는 콜백. 링크를 삭제한 뒤에도 부름
 * @param onPickImage 이미지 선택기를 여는 콜백
 * @param onDiscardSelectedImage 편집을 취소하거나 저장해 고른 이미지를 비울 때의 콜백
 * @param onSubmitEdit 편집한 내용을 저장할 때의 콜백. `situationIdToUpdate`는 상황을 바꾸지 않았으면 `null`
 * @param onDeleteLink 삭제를 확인했을 때의 콜백
 * @param events 수정과 삭제의 결과를 알리는 이벤트
 * @param onRequestAiArticle AI 요약을 요청하는 콜백. 사용자 링크 ID를 전달함
 * @param onClearAiArticleError AI 요약의 오류를 안내한 뒤의 콜백
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinkDetailScreen(
    userLinkuId: Long,
    linkTitle: String,
    categoryId: Long?,
    emotion: String,
    situationId: Long?,
    jobId: Long?,
    linkUrl: String,
    imageUrl: String? = "",
    selectedImageUri: Uri? = null,
    memo: String,
    tags: List<String>,
    aiSummary: String,
    isAiArticleLoading: Boolean,
    aiArticleErrorMessage: String?,
    categoryOptions: List<LinkCategoryOption>,
    onBack: () -> Unit,
    onPickImage: () -> Unit,
    onDiscardSelectedImage: () -> Unit,
    onSubmitEdit: (
        title: String,
        memo: String?,
        categoryId: Long?,
        emotionId: Long?,
        situationIdToUpdate: Long?,
    ) -> Unit,
    onDeleteLink: () -> Unit,
    events: Flow<LinkDetailEvent>,
    onRequestAiArticle: (Long) -> Unit,
    onClearAiArticleError: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors
    val font = MaterialTheme.linkuFont.font

    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val detailScrollState = rememberScrollState()
    val imeInsets = WindowInsets.ime
    val imeAnimationTargetInsets = WindowInsets.imeAnimationTarget

    var isMemoFocused by remember { mutableStateOf(false) }

    // IME가 표시될 때 메모 하단에는 키보드 높이의 절반만 추가합니다.
    val imeBottom = imeInsets.getBottom(density)
    val memoImeBottomPadding = if (isMemoFocused && imeBottom > 0) {
        with(density) { (imeBottom * 0.5f).toDp() }
    } else {
        0.dp
    }

    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var isAiSummaryMode by rememberSaveable(userLinkuId) { mutableStateOf(aiSummary.isNotBlank()) }

    var isDropdownVisible by rememberSaveable { mutableStateOf(false) }
    var isDeleteModalVisible by rememberSaveable { mutableStateOf(false) }
    var isAiArticleModalVisible by rememberSaveable { mutableStateOf(false) }
    var isDiscardEditModalVisible by rememberSaveable(userLinkuId) { mutableStateOf(false) }
    var aiArticleProgress by rememberSaveable { mutableFloatStateOf(0f) }

    var editToastMessage by rememberSaveable { mutableStateOf("") }
    var isEditToastVisible by rememberSaveable { mutableStateOf(false) }

    val emotionOptions = EmotionType.entries
    // 홈 화면과 동일한 매핑을 사용하되, 직업 조회 전이나 미지원 ID에는 임의 기본값을 적용하지 않습니다.
    val situationOptions = remember(jobId) {
        linkDetailSituationOptions(jobId)
    }

    var selectedTitle by rememberSaveable { mutableStateOf(linkTitle) }
    var selectedCategoryId by rememberSaveable(userLinkuId) { mutableStateOf(categoryId) }
    var selectedEmotion by rememberSaveable {
        mutableStateOf(
            EmotionType.entries.firstOrNull { it.tagName == emotion }
        )
    }
    var selectedSituationId by rememberSaveable(userLinkuId) { mutableStateOf(situationId) }
    var selectedMemo by rememberSaveable { mutableStateOf(memo) }

    // 편집 도중 상세 API가 갱신되어도 비교 기준이 움직이지 않도록 진입 시점의 값을 보관합니다.
    var editBaselineTitle by rememberSaveable(userLinkuId) { mutableStateOf(linkTitle) }
    var editBaselineMemo by rememberSaveable(userLinkuId) { mutableStateOf(memo) }
    var editBaselineCategoryId by rememberSaveable(userLinkuId) { mutableStateOf(categoryId) }
    var editBaselineEmotionId by rememberSaveable(userLinkuId) {
        mutableStateOf(
            EmotionType.entries.firstOrNull { option -> option.tagName == emotion }?.id?.value
        )
    }
    var editBaselineSituationId by rememberSaveable(userLinkuId) { mutableStateOf(situationId) }
    var isEditBaselineCaptured by rememberSaveable(userLinkuId) { mutableStateOf(false) }

    val isTitleValid = selectedTitle.isNotBlank()
    // 수정 모드에서는 저장 액션을 항상 제공하고, 조회 모드에서는 AI 요약이 없을 때만 생성 액션을 표시합니다.
    val shouldShowBottomAction = isEditMode || !isAiSummaryMode

    // 직업 변경 전에 저장한 링크도 기존 상황명을 유지하도록 표시값은 전체 목록에서 찾습니다.
    val selectedSituation = remember(selectedSituationId) {
        linkDetailSituation(selectedSituationId)
    }

    // ID를 기준으로 현재 선택 항목을 찾으면 목록이 늦게 도착해도 이름과 색상이 자동으로 갱신됩니다.
    val selectedCategoryOption = categoryOptions.firstOrNull { option ->
        option.id == selectedCategoryId
    }
    val selectedCategoryName = selectedCategoryOption?.name ?: "카테고리"
    val selectedCategoryColorStyle =
        selectedCategoryOption?.colorStyle ?: CategoryColorStyle.DEFAULT

    var openedDropdownType by rememberSaveable {
        mutableStateOf<LinkDetailDropdownType?>(null)
    }

    val isSituationSelectionReady =
        jobId != null && situationOptions.size == EXPECTED_SITUATION_OPTION_COUNT
    val isSituationChangeValid = isLinkDetailSituationChangeValid(
        selectedSituationId = selectedSituationId,
        baselineSituationId = editBaselineSituationId,
        isSituationSelectionReady = isSituationSelectionReady,
        situationOptions = situationOptions,
    )
    val situationIdToUpdate = linkDetailSituationIdToUpdate(
        selectedSituationId = selectedSituationId,
        baselineSituationId = editBaselineSituationId,
    )

    LaunchedEffect(
        isEditMode,
        isEditBaselineCaptured,
        isSituationSelectionReady,
        situationOptions,
        selectedSituationId,
        editBaselineSituationId,
    ) {
        val shouldResetSituationDraft = shouldResetLinkDetailSituationDraft(
            isEditMode = isEditMode,
            isEditBaselineCaptured = isEditBaselineCaptured,
            selectedSituationId = selectedSituationId,
            baselineSituationId = editBaselineSituationId,
            isSituationSelectionReady = isSituationSelectionReady,
            situationOptions = situationOptions,
        )

        if (!isSituationSelectionReady || shouldResetSituationDraft) {
            if (openedDropdownType == LinkDetailDropdownType.SITUATION) {
                openedDropdownType = null
            }
        }

        if (shouldResetSituationDraft) {
            // 기존 타 직업 상황은 유지하고, 사용자가 새로 고른 유효하지 않은 초안만 되돌립니다.
            selectedSituationId = editBaselineSituationId
        }
    }

    // 서버에 실제로 전달되는 정규화 값과 ID를 기준으로 변경 여부를 판단합니다.
    val hasEditChanges = isEditMode && isEditBaselineCaptured && (
        selectedImageUri != null ||
            selectedTitle.trim() != editBaselineTitle.trim() ||
            selectedMemo.trim() != editBaselineMemo.trim() ||
            selectedCategoryId != editBaselineCategoryId ||
            selectedEmotion?.id?.value != editBaselineEmotionId ||
            selectedSituationId != editBaselineSituationId
        )

    // 수정 모드에서는 유효한 제목과 실제 변경사항이 모두 있을 때만 완료 액션을 활성화합니다.
    val isSaveButtonEnabled =
        !isEditMode || (isTitleValid && hasEditChanges && isSituationChangeValid)

    // 수정 전 값으로 초안을 복원하고 링크 상세 화면을 유지한 채 수정 모드만 종료합니다.
    val discardEditChanges: () -> Unit = {
        selectedTitle = editBaselineTitle
        selectedMemo = editBaselineMemo
        selectedCategoryId = editBaselineCategoryId
        selectedEmotion = EmotionType.entries.firstOrNull { option ->
            option.id.value == editBaselineEmotionId
        }
        selectedSituationId = editBaselineSituationId
        onDiscardSelectedImage()
        openedDropdownType = null
        isEditMode = false
        isEditBaselineCaptured = false
        isDiscardEditModalVisible = false
    }

    // 상단 화살표와 시스템 뒤로가기가 동일한 변경 확인 흐름을 사용하도록 통합합니다.
    val requestBack: () -> Unit = {
        when {
            imeBottom > 0 -> {
                // 입력 중에는 화면 이동보다 키보드와 포커스를 먼저 정리합니다.
                softwareKeyboardController?.hide()
                focusManager.clearFocus(force = true)
            }
            isDiscardEditModalVisible -> isDiscardEditModalVisible = false
            openedDropdownType != null -> openedDropdownType = null
            hasEditChanges -> isDiscardEditModalVisible = true
            isEditMode -> discardEditChanges()
            else -> onBack()
        }
    }

    BackHandler(enabled = isEditMode) {
        requestBack()
    }

    ObserveAsEvents(events) { event ->
        when (event) {
            LinkDetailEvent.Updated -> {
                editToastMessage = "저장 완료!"
                isEditToastVisible = true

                // 저장한 이미지는 서버의 주소로 표시하므로 고른 이미지를 비움
                onDiscardSelectedImage()
                isEditMode = false
                isEditBaselineCaptured = false
                isDiscardEditModalVisible = false
                openedDropdownType = null
            }

            LinkDetailEvent.UpdateFailed -> {
                // 실패 시 수정 모드 유지 + 입력값도 그대로 유지
                editToastMessage = "수정에 실패했어요. 다시 시도해 주세요."
                isEditToastVisible = true
            }

            LinkDetailEvent.Deleted -> {
                isDeleteModalVisible = false
                onBack()
            }

            LinkDetailEvent.DeleteFailed -> {
                isDeleteModalVisible = false
                editToastMessage = "링크를 삭제하지 못했어요. 다시 시도해 주세요."
                isEditToastVisible = true
            }
        }
    }

    // 칩과 오버레이가 서로 다른 레이아웃에 있으므로 윈도우 좌표를 공통 기준으로 사용합니다.
    var screenBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var bodyBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var categoryChipBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var emotionChipBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var situationChipBoundsInWindow by remember { mutableStateOf<Rect?>(null) }

    val dropdownVerticalGapPx = with(density) { 12.dp.toPx() }
    val categoryDropdownOffset = calculateDropdownOffset(
        screenBoundsInWindow = screenBoundsInWindow,
        chipBoundsInWindow = categoryChipBoundsInWindow,
        verticalGapPx = dropdownVerticalGapPx,
    )
    val emotionDropdownOffset = calculateDropdownOffset(
        screenBoundsInWindow = screenBoundsInWindow,
        chipBoundsInWindow = emotionChipBoundsInWindow,
        verticalGapPx = dropdownVerticalGapPx,
    )
    val situationDropdownOffset = calculateEndAlignedDropdownOffset(
        screenBoundsInWindow = screenBoundsInWindow,
        chipBoundsInWindow = situationChipBoundsInWindow,
        verticalGapPx = dropdownVerticalGapPx,
    )

    // 본문 시작점을 화면 기준으로 변환해 동적인 헤더 높이만큼 딤 영역을 제외합니다.
    val dropdownDimTopPadding = screenBoundsInWindow?.let { screenBounds ->
        bodyBoundsInWindow?.let { bodyBounds ->
            with(density) {
                (bodyBounds.top - screenBounds.top).coerceAtLeast(0f).toDp()
            }
        }
    }

    val visibleTags = tags
        .filter { it.isNotBlank() }
        .take(4)
        .map { tag ->
            if (tag.startsWith("#")) tag else "#$tag"
        }

    // AI 결과는 수정 대상이 아니므로 편집 중에는 비활성 스타일로 일관되게 표시합니다.
    val readOnlyContentColor = LinkEditStyle.readOnlyContentColor(colors, dimmed = isEditMode)
    val aiSectionBorderBrush = LinkEditStyle.aiBorder(colors, dimmed = isEditMode)
    val aiSectionSparkleRes = LinkEditStyle.aiIcon(dimmed = isEditMode)

    LaunchedEffect(linkTitle, categoryId, emotion, situationId, memo, isEditMode) {
        if (!isEditMode) {
            selectedTitle = linkTitle
            selectedCategoryId = categoryId
            selectedEmotion = EmotionType.entries.firstOrNull { it.tagName == emotion }
            selectedSituationId = situationId
            editBaselineSituationId = situationId
            selectedMemo = memo
        }
    }

    LaunchedEffect(isAiArticleLoading) {
        if (isAiArticleLoading) {
            aiArticleProgress = 0f

            while (isAiArticleLoading && aiArticleProgress < 0.9f) {
                delay(100.milliseconds)

                aiArticleProgress = when {
                    aiArticleProgress < 0.5f -> {
                        (aiArticleProgress +
                                0.025f).coerceAtMost(0.5f)
                    }

                    aiArticleProgress < 0.75f -> {
                        (aiArticleProgress +
                                0.01f).coerceAtMost(0.75f)
                    }

                    else -> {
                        (aiArticleProgress +
                                0.003f).coerceAtMost(0.9f)
                    }
                }
            }
        }
    }

    LaunchedEffect(aiSummary, isAiArticleLoading) {
        if (!isAiArticleLoading && aiSummary.isNotBlank()) {
            aiArticleProgress = 1f

            if (isAiArticleModalVisible) {
                delay(250.milliseconds)
            }

            isAiArticleModalVisible = false
            isAiSummaryMode = true
        }
    }

    LaunchedEffect(aiArticleErrorMessage) {
        if (aiArticleErrorMessage != null) {
            isAiArticleModalVisible = false
            aiArticleProgress = 0f

            editToastMessage = aiArticleErrorMessage
            isEditToastVisible = true

            onClearAiArticleError()
        }
    }

    LaunchedEffect(isEditMode, isMemoFocused, density) {
        if (!isEditMode || !isMemoFocused) return@LaunchedEffect

        snapshotFlow {
            Triple(
                imeInsets.getBottom(density),
                imeAnimationTargetInsets.getBottom(density),
                detailScrollState.maxValue,
            )
        }.collectLatest { (currentImeBottom, targetImeBottom, measuredMaxValue) ->
            val isImeShown = currentImeBottom > 0
            val isImeAnimationFinished =
                targetImeBottom <= 0 || currentImeBottom >= targetImeBottom
            val isScrollMeasured = measuredMaxValue != Int.MAX_VALUE

            if (!isImeShown || !isImeAnimationFinished || !isScrollMeasured) {
                return@collectLatest
            }

            // 최종 IME 여백과 늘어난 메모 높이가 측정된 다음 화면 최하단으로 이동합니다.
            withFrameNanos { }

            val latestMaxValue = detailScrollState.maxValue
            if (
                latestMaxValue != Int.MAX_VALUE &&
                latestMaxValue > detailScrollState.value
            ) {
                detailScrollState.animateScrollTo(latestMaxValue)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.white)
            .onGloballyPositioned { coordinates ->
                screenBoundsInWindow = coordinates.boundsInWindow()
            }
            .pointerInput(focusManager) {
                // 자식이 소비하지 않은 배경 탭에서만 입력 포커스를 해제합니다.
                detectTapGestures {
                    focusManager.clearFocus(force = true)
                }
            }
    ) {
        // IME가 나타나도 상단바는 고정하고, 아래 본문 영역만 줄어들도록 전체 높이를 점유합니다.
        // 딤은 시스템 내비게이션 바 뒤까지 덮어야 하므로 화면 루트가 아닌 본문과 하단 버튼에 인셋을 적용합니다.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
        ) {
            // 헤더의 둥근 하단 모서리 뒤에도 본문과 동일한 딤 배경이 이어지도록 합니다.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (openedDropdownType != null) {
                            colors.black.copy(alpha = 0.5f)
                        } else {
                            colors.white
                        }
                    )
            ) {
                LinkDetailTopBar(
                    linkTitle = selectedTitle,
                    originalLinkTitle = linkTitle,
                    category = selectedCategoryName,
                    categoryColorStyle = selectedCategoryColorStyle,
                    emotion = selectedEmotion?.tagName ?: "감정",
                    situation = selectedSituation?.tagName ?: "상황",
                    isEditMode = isEditMode,
                    isCategoryDropdownOpen = openedDropdownType == LinkDetailDropdownType.CATEGORY,
                    isEmotionDropdownOpen = openedDropdownType == LinkDetailDropdownType.EMOTION,
                    isSituationDropdownOpen = openedDropdownType == LinkDetailDropdownType.SITUATION,
                    isSituationSelectionEnabled = isSituationSelectionReady,
                    onBack = requestBack,
                    onMoreClick = {
                        isDropdownVisible = !isDropdownVisible
                    },
                    onLinkGoClick = { uriHandler.openUri(linkUrl) },
                    onCategoryClick = {
                        if (categoryOptions.isNotEmpty()) {
                            openedDropdownType =
                                if (openedDropdownType == LinkDetailDropdownType.CATEGORY) null
                                else LinkDetailDropdownType.CATEGORY
                        }
                    },
                    onEmotionClick = {
                        openedDropdownType =
                            if (openedDropdownType == LinkDetailDropdownType.EMOTION) null
                            else LinkDetailDropdownType.EMOTION
                    },
                    onSituationClick = {
                        if (isSituationSelectionReady) {
                            openedDropdownType =
                                if (openedDropdownType == LinkDetailDropdownType.SITUATION) null
                                else LinkDetailDropdownType.SITUATION
                        }
                    },
                    onCategoryChipBoundsChanged = { bounds ->
                        categoryChipBoundsInWindow = bounds
                    },
                    onEmotionChipBoundsChanged = { bounds ->
                        emotionChipBoundsInWindow = bounds
                    },
                    onSituationChipBoundsChanged = { bounds ->
                        situationChipBoundsInWindow = bounds
                    },
                    onTitleChange = { newTitle ->
                        selectedTitle = newTitle
                    },
                    onTitleClearClick = {
                        selectedTitle = ""
                    }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        bodyBoundsInWindow = coordinates.boundsInWindow()
                    }
                    .verticalScroll(detailScrollState)
                    .padding(top = 25.dp, start = 20.dp, end = 20.dp)
            ) {
                Box {
                    AsyncImage(
                        // 갤러리 선택 URI를 우선하고 서버 이미지 URL에만 공통 정책을 적용합니다.
                        model = selectedImageUri ?: imageUrl.toImageUrl(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.img_link_detail_default),
                        error = painterResource(R.drawable.img_link_detail_default),
                        fallback = painterResource(R.drawable.img_link_detail_default),
                        onLoading = {
                            Timber.tag("LinkDetailScreen.kt")
                                .d("[LinkDetailScreen] loading: ${selectedImageUri ?: imageUrl}")
                        },
                        onSuccess = {
                            Timber.tag("LinkDetailScreen.kt")
                                .d("[LinkDetailScreen] success: ${selectedImageUri ?: imageUrl}")
                        },
                        onError = { state ->
                            Timber.tag("LinkDetailScreen.kt")
                                .e(state.result.throwable, "[LinkDetailScreen] error: ${selectedImageUri ?: imageUrl}")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(LinkEditStyle.fieldShape)
                            .alpha(if (isEditMode) 0.6f else 1f)
                            .border(
                                width = 1.dp,
                                color = colors.gray[200],
                                shape = LinkEditStyle.fieldShape
                            )
                    )

                    if(isEditMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .noRippleClickable(onClick = onPickImage),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(colors.gray[700])
                                    .alpha(0.6f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_camera_white),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .height(24.dp)
                                        .padding(top = 5.dp)
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                Text(
                                    text = "사진 변경",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.white
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LinkEditStyle.fieldShape)
                        .border(
                            width = 1.dp,
                            color = colors.gray[200],
                            shape = LinkEditStyle.fieldShape
                        )
                        .background(colors.white)
                        .padding(top = 7.5.dp, start = 22.dp, end = 8.5.dp, bottom = 7.5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = linkUrl,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 24.sp,
                            color = readOnlyContentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (isEditMode) {
                                        Modifier.padding(vertical = 7.5.dp)
                                    } else {
                                        Modifier.padding(0.dp)
                                    }
                                )
                        )

                        if (!isEditMode) {
                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = "복사",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.gray[600],
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.gray[200])
                                    .noRippleClickable {
                                        coroutineScope.launch {
                                            clipboard.setClipEntry(
                                                ClipEntry(
                                                    ClipData.newPlainText("linkUrl", linkUrl)
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 13.5.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (isAiSummaryMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 25.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(aiSectionSparkleRes),
                                contentDescription = null,
                                modifier = Modifier.height(15.dp)
                            )

                            Text(
                                text = "AI 태그",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = readOnlyContentColor
                            )
                        }

                        if (visibleTags.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                visibleTags.forEach { tag ->
                                    Text(
                                        text = tag,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = readOnlyContentColor,
                                        lineHeight = 20.sp,
                                        modifier = Modifier
                                            .clip(LinkEditStyle.aiTagShape)
                                            .border(1.dp, aiSectionBorderBrush, LinkEditStyle.aiTagShape)
                                            .background(colors.white)
                                            .padding(horizontal = 15.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(aiSectionSparkleRes),
                                contentDescription = null,
                                modifier = Modifier.height(15.dp)
                            )

                            Text(
                                text = "AI 링크 요약",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = readOnlyContentColor
                            )
                        }

                        Text(
                            text = aiSummary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = readOnlyContentColor,
                            lineHeight = 20.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(LinkEditStyle.fieldShape)
                                .border(1.dp, aiSectionBorderBrush, LinkEditStyle.fieldShape)
                                .background(colors.white)
                                .padding(horizontal = 22.dp, vertical = 16.dp)
                        )
                    }
                }

                val shouldShowMemo = isEditMode || selectedMemo.isNotBlank()

                // 메모 UI가 숨겨져도 기존 화면 하단 여백은 동일하게 유지합니다.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (shouldShowMemo) 22.dp else 0.dp,
                            bottom = 50.dp,
                        )
                        .padding(bottom = memoImeBottomPadding)
                ) {
                    // 조회 모드는 내용이 있을 때만, 수정 모드는 빈 메모여도 입력란을 표시합니다.
                    if (shouldShowMemo) {
                        Text(
                            text = "메모",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.black
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (isEditMode) {
                            BasicTextField(
                                value = selectedMemo,
                                onValueChange = { newMemo ->
                                    selectedMemo = newMemo.take(MAX_MEMO_LENGTH)
                                },
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFamily = font,
                                    lineHeight = 20.sp,
                                    color = colors.black
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isMemoFocused = it.isFocused }
                                    .clip(LinkEditStyle.fieldShape)
                                    .background(colors.gray[100])
                                    .padding(horizontal = 22.dp, vertical = 15.5.dp),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (selectedMemo.isBlank()) {
                                            Text(
                                                text = "메모를 입력해 주세요.",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Normal,
                                                fontFamily = font,
                                                lineHeight = 20.sp,
                                                color = colors.gray[400]
                                            )
                                        }

                                        innerTextField()
                                    }
                                }
                            )
                        } else {
                            Text(
                                text = selectedMemo,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 20.sp,
                                color = colors.black,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(LinkEditStyle.fieldShape)
                                    .background(colors.gray[100])
                                    .padding(horizontal = 22.dp, vertical = 15.5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    if (shouldShowBottomAction) {
                        Spacer(modifier = Modifier.height(50.dp))
                    }
                }
            }
        }

        if (isDropdownVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .noRippleClickable {
                        isDropdownVisible = false
                    }
            )

            LinkDetailCustomDropdown(
                onAction = { action ->
                    isDropdownVisible = false
                    openedDropdownType = null

                    when (action) {
                        LinkDetailMenu.EDIT -> {
                            // 변경 여부는 편집 진입 당시 화면에 표시된 값을 고정 기준으로 비교합니다.
                            editBaselineTitle = selectedTitle
                            editBaselineMemo = selectedMemo
                            editBaselineCategoryId = selectedCategoryId
                            editBaselineEmotionId = selectedEmotion?.id?.value
                            editBaselineSituationId = selectedSituationId
                            isEditBaselineCaptured = true
                            isEditMode = true
                        }

                        LinkDetailMenu.DELETE -> {
                            isDeleteModalVisible = true
                        }

                        LinkDetailMenu.SHARE -> {
                            val shareText = buildString {
                                appendLine(selectedTitle)
                                append(linkUrl)
                            }

                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                putExtra(Intent.EXTRA_TITLE, selectedTitle)
                                putExtra(Intent.EXTRA_SUBJECT, selectedTitle)
                            }

                            val shareIntent = Intent.createChooser(sendIntent, "링크 공유하기")
                            context.startActivity(shareIntent)
                        }

                        LinkDetailMenu.GO -> {
                            uriHandler.openUri(linkUrl)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 62.dp, end = 20.dp)
                    .zIndex(2f)
            )
        }

        if (isDeleteModalVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LinkEditStyle.modalScrim)
                    .zIndex(1f)
                    .noRippleClickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DeleteLinkModal(
                        onDismiss = {
                            isDeleteModalVisible = false
                        },
                        onConfirm = {
                            onDeleteLink()
                        }
                    )
                }
            }
        }

        if (isAiArticleModalVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LinkEditStyle.modalScrim)
                    .zIndex(2f)
                    .noRippleClickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                AIArticleModal(
                    progress = aiArticleProgress,
                    onQuit = {
                        isAiArticleModalVisible = false
                    },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        if (openedDropdownType != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .noRippleClickable {
                        openedDropdownType = null
                    }
            ) {
                dropdownDimTopPadding?.let { dimTopPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = dimTopPadding)
                            .background(colors.black.copy(alpha = 0.5f))
                    )
                }
            }

            when (openedDropdownType) {
                LinkDetailDropdownType.CATEGORY -> {
                    categoryDropdownOffset?.let { dropdownOffset ->
                        LinkDetailCategoryDropdown(
                            categories = categoryOptions,
                            selectedCategoryId = selectedCategoryId,
                            onCategoryClick = {
                                selectedCategoryId = it.id
                                openedDropdownType = null
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { dropdownOffset }
                                .zIndex(2f)
                        )
                    }
                }

                LinkDetailDropdownType.EMOTION -> {
                    emotionDropdownOffset?.let { dropdownOffset ->
                        LinkDetailEmotionDropdown(
                            emotions = emotionOptions,
                            selectedEmotion = selectedEmotion?.tagName.orEmpty(),
                            onEmotionClick = {
                                selectedEmotion = it
                                openedDropdownType = null
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { dropdownOffset }
                                .zIndex(2f)
                        )
                    }
                }

                LinkDetailDropdownType.SITUATION -> {
                    situationDropdownOffset?.let { dropdownOffset ->
                        LinkDetailSituationDropdown(
                            situations = situationOptions,
                            selectedSituation = selectedSituation,
                            onSituationClick = {
                                selectedSituationId = it.id.value
                                openedDropdownType = null
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset { dropdownOffset }
                                .zIndex(2f)
                        )
                    }
                }

                null -> Unit
            }
        }

        if (shouldShowBottomAction) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 20.dp)
                    .align(Alignment.BottomCenter)
                    .clip(GradientButtonStyle.shape)
                    .background(
                        GradientButtonStyle.brush(
                            enabled = !isEditMode || isSaveButtonEnabled,
                            colors = colors,
                        )
                    )
                    .padding(vertical = 15.dp)
                    .noRippleClickable(enabled = isSaveButtonEnabled) {
                        if (isEditMode) {
                            onSubmitEdit(
                                selectedTitle.trim(),
                                selectedMemo,
                                selectedCategoryId,
                                selectedEmotion?.id?.value,
                                situationIdToUpdate,
                            )
                        } else {
                            isAiArticleModalVisible = true
                            openedDropdownType = null

                            if (!isAiArticleLoading) {
                                aiArticleProgress = 0f
                                onRequestAiArticle(userLinkuId)
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isEditMode) {
                    Text(
                        text = "완료",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.white
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.ic_sparkles),
                        contentDescription = null,
                        modifier = Modifier.height(17.51.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = "AI 요약",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.white
                    )
                }
            }
        }

        TimedCustomToastMessage(
            visible = isEditToastVisible,
            toastMessage = editToastMessage,
            onDismiss = {
                isEditToastVisible = false
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 48.dp)
                .zIndex(3f)
        )

        if (isDiscardEditModalVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LinkEditStyle.modalScrim)
                    .zIndex(4f)
                    .noRippleClickable {
                        // 딤 배경은 계속 수정하기와 동일하게 초안을 유지하고 모달만 닫습니다.
                        isDiscardEditModalVisible = false
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .noRippleClickable { },
                    contentAlignment = Alignment.Center,
                ) {
                    DiscardLinkEditModal(
                        onExit = {
                            // 나가기는 상세 화면을 유지하고 수정 전 상태로만 돌아갑니다.
                            discardEditChanges()
                        },
                        onContinue = {
                            // 계속 수정하기는 초안과 비교 기준을 그대로 둔 채 모달만 닫습니다.
                            isDiscardEditModalVisible = false
                        },
                    )
                }
            }
        }
    }
}

@Preview(name = "기본", showBackground = true)
@Composable
private fun PreviewLinkDetailScreen() {
    LinkDetailPreview(aiArticleErrorMessage = null)
}

@Preview(name = "AI 요약 실패", showBackground = true)
@Composable
private fun PreviewLinkDetailScreenAiArticleError() {
    LinkDetailPreview(
        aiArticleErrorMessage = stringResource(LinkR.string.link_ai_article_crawling_prohibited),
    )
}

/**
 * 링크 상세 화면 전체를 그리는 프리뷰의 틀입니다.
 *
 * @param aiArticleErrorMessage 토스트로 표시할 AI 요약의 실패 문구. 없으면 `null`
 */
@Composable
private fun LinkDetailPreview(aiArticleErrorMessage: String?) {
    // 카테고리 더미데이터
    val categoryOptions = listOf(
        LinkCategoryOption(1L, "카테고리2", CategoryColorStyle.categoryStyleList[0]),
        LinkCategoryOption(2L, "카테고리3", CategoryColorStyle.categoryStyleList[1]),
        LinkCategoryOption(3L, "카테고리4", CategoryColorStyle.categoryStyleList[2]),
        LinkCategoryOption(4L, "카테고리5", CategoryColorStyle.categoryStyleList[3]),
        LinkCategoryOption(5L, "카테고리6", CategoryColorStyle.categoryStyleList[4]),
        LinkCategoryOption(6L, "카테고리7", CategoryColorStyle.categoryStyleList[5])
    )

    ThemeProvider {
        LinkDetailScreen(
            userLinkuId = 1L,
            linkTitle = "3일만에 오픽 AL 꿀팁",
            categoryId = 1L,
            emotion = "평온",
            situationId = 10L,
            jobId = 2L,
            linkUrl = "https://blog.naver.com/linkU/1234567890",
            memo = "오픽 시험 준비시 도움이 되는 내용 정리",
            tags = listOf("오픽", "AL", "영어회화", "자격증"),
            aiSummary = "",
            isAiArticleLoading = false,
            aiArticleErrorMessage = aiArticleErrorMessage,
            onRequestAiArticle = { },
            onClearAiArticleError = { },
            categoryOptions = categoryOptions,
            onBack = { },
            onPickImage = { },
            onDiscardSelectedImage = { },
            onSubmitEdit = { _, _, _, _, _ -> },
            onDeleteLink = { },
            events = emptyFlow(),
        )
    }
}
