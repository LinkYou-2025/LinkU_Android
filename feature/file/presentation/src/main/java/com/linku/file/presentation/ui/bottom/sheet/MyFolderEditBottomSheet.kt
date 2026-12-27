package com.linku.file.presentation.ui.bottom.sheet

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.file.domain.model.FolderSimpleInfo

private const val FOLDER_NAME_MAX_LENGTH = 10
private const val TITLE = "폴더명을 변경하시겠습니까?"
private const val BODY = "변경할 폴더명을 입력해주세요!"

/**
 * 선택한 내 폴더의 이름을 변경하는 바텀시트입니다.
 *
 * @param visible 바텀시트 표시 여부
 * @param folder 이름을 바꿀 폴더. 현재 이름을 입력란의 안내 문구로 표시함
 * @param onConfirm 저장 버튼 콜백. 입력한 폴더 이름을 전달함
 * @param onDismiss 바텀시트를 닫을 때의 콜백
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MyFolderEditBottomSheet(
    visible: Boolean,
    folder: FolderSimpleInfo?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    TextFieldFileBottomSheet(
        title = TITLE,
        body = BODY,
        placeholderText = folder?.folderName ?: "에러",
        visible = visible,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        ),
        maxTextLength = FOLDER_NAME_MAX_LENGTH,
        onTextDeliver = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview(name = "입력 전", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun MyFolderEditEmptyPreview() {
    LinkuPreview {
        FileBottomSheetContent(
            title = TITLE,
            body = BODY,
            buttonText = "저장",
            isReady = false,
            onConfirm = {},
        ) {
            FileBottomSheetTextField(
                value = "",
                onValueChange = {},
                placeholderText = "단어장",
                enabled = true,
            )
        }
    }
}

@Preview(name = "입력 후", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun MyFolderEditFilledPreview() {
    LinkuPreview {
        FileBottomSheetContent(
            title = TITLE,
            body = BODY,
            buttonText = "저장",
            isReady = true,
            onConfirm = {},
        ) {
            FileBottomSheetTextField(
                value = "일본어 단어장",
                onValueChange = {},
                placeholderText = "단어장",
                enabled = true,
            )
        }
    }
}
