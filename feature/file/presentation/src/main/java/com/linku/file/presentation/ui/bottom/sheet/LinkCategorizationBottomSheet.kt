package com.linku.file.presentation.ui.bottom.sheet

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.error
import coil3.request.fallback
import coil3.request.placeholder
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.designsystem.R as DesignR
import com.linku.core.designsystem.component.CheckIndicatorStyle
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.FileSheetStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.domain.fileDomainDisplayOrNull
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.component.CheckIndicator
import com.linku.file.presentation.R

/**
 * 현재 폴더에 추가할 미분류 링크를 고르는 바텀시트입니다.
 *
 * @param visible 바텀시트 표시 여부
 * @param parentFolderName 제목에 표시할 상위 폴더 이름
 * @param links 고를 수 있는 미분류 링크 목록
 * @param onConfirm 추가 버튼 콜백. 고른 순서대로 링크를 전달함
 * @param onDismiss 바텀시트를 닫을 때의 콜백
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LinkCategorizationBottomSheet(
    visible: Boolean,
    parentFolderName: String,
    links: List<LinkItemInfo>,
    onConfirm: (List<LinkItemInfo>) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedLinks = remember { mutableStateListOf<LinkItemInfo>() }

    FileBottomSheet(
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
        ),
        title = stringResource(
            R.string.link_categorization_bottom_sheet_title,
            parentFolderName,
        ),
        body = stringResource(R.string.link_categorization_bottom_sheet_body),
        buttonText = stringResource(R.string.link_categorization_bottom_sheet_add),
        isReady = selectedLinks.isNotEmpty(),
        visible = visible,
        // 이어지는 onDismiss가 선택을 비우므로 목록을 복사해 전달함
        onOkay = { onConfirm(selectedLinks.toList()) },
        onDismiss = {
            selectedLinks.clear()
            onDismiss()
        },
    ) {
        LinkCategorizationLinkList(
            links = links,
            selectedLinks = selectedLinks,
            onSelectionChange = { link, selected ->
                if (selected) {
                    if (selectedLinks.none { it.userLinkuId == link.userLinkuId }) {
                        selectedLinks.add(link)
                    }
                } else {
                    selectedLinks.removeAll { it.userLinkuId == link.userLinkuId }
                }
            },
        )
    }
}

/**
 * 체크 표시로 여러 링크를 고르는 목록입니다.
 *
 * @param links 표시할 링크 목록
 * @param selectedLinks 고른 링크 목록
 * @param onSelectionChange 링크를 고르거나 해제할 때의 콜백
 */
@Composable
private fun LinkCategorizationLinkList(
    links: List<LinkItemInfo>,
    selectedLinks: List<LinkItemInfo>,
    onSelectionChange: (link: LinkItemInfo, selected: Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 270.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = links,
            key = LinkItemInfo::userLinkuId,
        ) { link ->
            LinkCategorizationLinkItem(
                link = link,
                selected = selectedLinks.any { it.userLinkuId == link.userLinkuId },
                onSelectionChange = { selected ->
                    onSelectionChange(link, selected)
                },
            )
        }
    }
}

/** 분류 시트에서 표시 호스트와 선택 상태를 보여 주는 한 행입니다. */
@Composable
internal fun LinkCategorizationLinkItem(
    link: LinkItemInfo,
    selected: Boolean,
    onSelectionChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.linkuColors
    val context = LocalContext.current
    val domain = fileDomainDisplayOrNull(link.url)
    val domainIcon = domain?.logoResId?.let { painterResource(it) }
    val thumbnailRequest = remember(context, link.linkuImageUrl) {
        ImageRequest.Builder(context)
            .data(link.linkuImageUrl)
            .crossfade(true)
            .placeholder(DesignR.drawable.link_categorization_default)
            .error(DesignR.drawable.link_categorization_default)
            .fallback(DesignR.drawable.link_categorization_default)
            .build()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FileSheetStyle.categorizationThumbnailSize)
            .semantics {
                toggleableState = ToggleableState(selected)
            }
            .noRippleClickable(role = Role.Checkbox) {
                onSelectionChange(!selected)
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckIndicator(
            checked = selected,
            style = CheckIndicatorStyle.Outlined,
        )

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(FileSheetStyle.categorizationThumbnailSize)
                .dropShadow(
                    shape = FileSheetStyle.categorizationThumbnailShape,
                    shadow = FileSheetStyle.categorizationThumbnailShadow,
                )
                .clip(FileSheetStyle.categorizationThumbnailShape)
                .background(colors.gray[100]),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                modifier = Modifier.fillMaxSize(),
                model = thumbnailRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Spacer(modifier = Modifier.height(7.dp))

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = link.title,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight(500),
                color = colors.black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.gray[200]),
                    contentAlignment = Alignment.Center,
                ) {
                    domainIcon?.let { icon ->
                        Image(
                            modifier = Modifier.fillMaxSize(),
                            painter = icon,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                Text(
                    modifier = Modifier.weight(1f),
                    text = domain?.host
                        ?: stringResource(R.string.link_categorization_domain_placeholder),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight(400),
                    color = colors.gray[800],
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
        }
    }
}

private val previewLinks = listOf("일본어 듣기 연습 유튜브", "JLPT N2 필수 단어 모음", "문법 정리 노트").mapIndexed { index, title ->
    LinkItemInfo(
        userLinkuId = index + 1L,
        parentFolderId = 1L,
        title = title,
        url = "https://www.youtube.com",
        linkuImageUrl = null,
        createdAt = null,
    )
}

/**
 * 링크 분류 시트의 내용을 고른 링크만 바꿔 그리는 프리뷰 공통 내용입니다.
 *
 * @param selectedLinks 고른 링크 목록
 */
@Composable
private fun LinkCategorizationPreviewContent(selectedLinks: List<LinkItemInfo>) {
    LinkuPreview {
        FileBottomSheetContent(
            title = stringResource(R.string.link_categorization_bottom_sheet_title, "어학"),
            body = stringResource(R.string.link_categorization_bottom_sheet_body),
            buttonText = stringResource(R.string.link_categorization_bottom_sheet_add),
            isReady = selectedLinks.isNotEmpty(),
            onConfirm = {},
        ) {
            LinkCategorizationLinkList(
                links = previewLinks,
                selectedLinks = selectedLinks,
                onSelectionChange = { _, _ -> },
            )
        }
    }
}

@Preview(name = "링크 선택 전", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun LinkCategorizationUnselectedPreview() {
    LinkCategorizationPreviewContent(selectedLinks = emptyList())
}

@Preview(name = "링크 선택 후", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun LinkCategorizationSelectedPreview() {
    LinkCategorizationPreviewContent(selectedLinks = previewLinks.take(1))
}
