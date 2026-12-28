package com.linku.file.presentation.ui.bottom.sheet

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.designsystem.theme.LinkuPreview

private const val FOLDER_NAME_MAX_LENGTH = 10
private const val TITLE = "새로운 폴더를 추가하시겠습니까?"
private const val BODY = "폴더명을 입력해주세요!"
private const val PLACEHOLDER = "폴더명은 최대 10자입니다."

/**
 * 현재 카테고리에 새 내 폴더를 생성하는 바텀시트입니다.
 *
 * @param visible 바텀시트 표시 여부
 * @param onConfirm 저장 버튼 콜백. 입력한 폴더 이름을 전달함
 * @param onDismiss 바텀시트를 닫을 때의 콜백
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewMyFolderBottomSheet(
    visible: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    TextFieldFileBottomSheet(
        title = TITLE,
        body = BODY,
        placeholderText = PLACEHOLDER,
        visible = visible,
        maxTextLength = FOLDER_NAME_MAX_LENGTH,
        onTextDeliver = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview(name = "입력 전", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun NewMyFolderEmptyPreview() {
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
                placeholderText = PLACEHOLDER,
                enabled = true,
            )
        }
    }
}

@Preview(name = "입력 후", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun NewMyFolderFilledPreview() {
    LinkuPreview {
        FileBottomSheetContent(
            title = TITLE,
            body = BODY,
            buttonText = "저장",
            isReady = true,
            onConfirm = {},
        ) {
            FileBottomSheetTextField(
                value = "단어장",
                onValueChange = {},
                placeholderText = PLACEHOLDER,
                enabled = true,
            )
        }
    }
}
