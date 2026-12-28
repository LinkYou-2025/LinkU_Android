package com.linku.file.presentation.ui.bottom.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.FileSheetStyle
import com.linku.core.designsystem.theme.linkuColors

/**
 * 파일 기능의 바텀시트가 공유하는 제목, 본문, 확인 버튼과 ModalBottomSheet 셸입니다.
 *
 * 확인 버튼은 [isReady]일 때만 동작하며 [onOkay]를 먼저 호출한 뒤 [onDismiss]를
 * 호출합니다. 기능별 상태 변경과 비동기 작업은 이 셸이 아니라 호출자가 담당합니다.
 *
 * @param modifier ModalBottomSheet에 적용할 수정자입니다.
 * @param sheetState 바텀시트의 펼침 상태입니다.
 * @param title 바텀시트 제목입니다.
 * @param body 제목 아래에 표시할 안내 문구입니다.
 * @param buttonText 확인 버튼 문구입니다.
 * @param visible 바텀시트 표시 여부입니다.
 * @param isReady 확인 버튼 활성화 여부입니다.
 * @param onOkay 활성화된 확인 버튼을 눌렀을 때 먼저 호출되는 콜백입니다.
 * @param onDismiss 바텀시트를 닫을 때 호출되는 콜백입니다.
 * @param content 기능별 본문 UI입니다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FileBottomSheet(
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    title: String,
    body: String,
    buttonText: String,
    visible: Boolean,
    isReady: Boolean = true,
    onOkay: () -> Unit = {},
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.linkuColors
    
    if(visible) {
        ModalBottomSheet(
            // ModalBottomSheet는 전달된 modifier 뒤에 드래그 위치 보정을 추가합니다.
            // 여기서 외곽 그림자를 그리면 닫힘 중 Dialog 원점에 남으므로 적용하지 않습니다.
            modifier = modifier,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 15.dp, bottom = 16.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.gray[300]),
                )
            },

            // 딤 효과 수치
            scrimColor = colors.black.copy(alpha = 0.5f),
            sheetState = sheetState,
            onDismissRequest = onDismiss,
            shape = FileSheetStyle.shape,
            tonalElevation = 0.dp,
            containerColor = colors.white,
        ) {
            FileBottomSheetContent(
                title = title,
                body = body,
                buttonText = buttonText,
                isReady = isReady,
                onConfirm = {
                    onOkay()
                    onDismiss()
                },
                content = content,
            )
        }
    }
}

/**
 * 파일 바텀시트 안의 제목, 안내 문구, 본문과 확인 버튼입니다.
 *
 * 프리뷰는 별도 창으로 뜨는 시트를 그리지 못하므로 시트의 모양은 이 컴포저블로 확인합니다.
 *
 * @param title 바텀시트 제목
 * @param body 제목 아래에 표시할 안내 문구
 * @param buttonText 확인 버튼 문구
 * @param isReady 확인 버튼 활성화 여부
 * @param onConfirm 활성화된 확인 버튼을 누를 때의 콜백
 * @param content 기능별 본문 UI
 */
@Composable
internal fun FileBottomSheetContent(
    title: String,
    body: String,
    buttonText: String,
    isReady: Boolean,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .wrapContentHeight()
            .padding(top = 7.dp)
            .padding(bottom = 20.dp)
            .padding(horizontal = 20.dp),
    ) {

        Text(
            modifier = Modifier
                .padding(start = 10.dp),
            text = title,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight(500),
            color = colors.black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            modifier = Modifier
                .padding(start = 10.dp),
            text = body,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            color = colors.gray[600],
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(19.dp))

        content()

        Spacer(modifier = Modifier.height(40.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .then(
                    if (isReady) {
                        Modifier.dropShadow(
                            shape = FileSheetStyle.controlShape,
                            shadow = FileSheetStyle.buttonShadow,
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(shape = FileSheetStyle.controlShape)
                .then(
                    if (isReady) {
                        Modifier.background(colors.maincolor)
                    } else {
                        Modifier.background(colors.gray[300])
                    }
                )
                .noRippleClickable(
                    enabled = isReady,
                    role = Role.Button,
                    onClick = onConfirm,
                )
        ){
            Text(
                modifier = Modifier.align(Alignment.Center),
                text = buttonText,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight(700),
                color = colors.white,
                textAlign = TextAlign.Center,
            )
        }
    }
}
