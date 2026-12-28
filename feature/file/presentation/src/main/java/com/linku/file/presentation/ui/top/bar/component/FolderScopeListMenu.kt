package com.linku.file.presentation.ui.top.bar.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.gradientTint
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.FolderMenuStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors

/**
 * "나의 폴더"와 "공유폴더" 사이를 전환하는 드롭다운 메뉴입니다.
 *
 * @param isSharedFolders 현재 공유폴더를 보고 있는지 여부
 * @param personalLabel 나의 폴더 항목의 문구
 * @param sharedLabel 공유폴더 항목의 문구
 * @param expanded 메뉴의 펼침 여부
 * @param onDismissRequest 메뉴 바깥을 누르거나 메뉴를 닫으려 할 때의 콜백
 * @param onSelectMyFolders 나의 폴더 선택 콜백. 이미 선택되어 있으면 불리지 않음
 * @param onSelectSharedFolders 공유폴더 선택 콜백. 이미 선택되어 있으면 불리지 않음
 * @param modifier 메뉴에 적용할 Modifier
 */
@Composable
internal fun FolderScopeListMenu(
    isSharedFolders: Boolean,
    personalLabel: String,
    sharedLabel: String,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onSelectMyFolders: () -> Unit,
    onSelectSharedFolders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.linkuColors

    /*
    * 상단 폴더 목록 메뉴
    *
    * 구조:
    * [ v 나의 폴더     ]
    * [   공유받은 폴더 ]
    * */

    DropdownMenu(
        modifier = modifier
            .width(180.dp)
            .padding(vertical = 15.dp),
        shape = FolderMenuStyle.shape,

        //
        offset = DpOffset(0.dp, 10.dp),
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = colors.white
    ) {
        FolderScopeListMenuContent(
            isSharedFolders = isSharedFolders,
            personalLabel = personalLabel,
            sharedLabel = sharedLabel,
            onSelectMyFolders = onSelectMyFolders,
            onSelectSharedFolders = onSelectSharedFolders,
        )
    }
}

/**
 * 폴더 범위 메뉴 안의 두 항목입니다.
 *
 * @param isSharedFolders 현재 공유폴더를 보고 있는지 여부
 * @param personalLabel 나의 폴더 항목의 문구
 * @param sharedLabel 공유폴더 항목의 문구
 * @param onSelectMyFolders 나의 폴더 선택 콜백
 * @param onSelectSharedFolders 공유폴더 선택 콜백
 */
@Composable
private fun FolderScopeListMenuContent(
    isSharedFolders: Boolean,
    personalLabel: String,
    sharedLabel: String,
    onSelectMyFolders: () -> Unit,
    onSelectSharedFolders: () -> Unit,
) {
    // 선택된 폴더
    val selectedText = if (isSharedFolders) sharedLabel else personalLabel

    Column(
        verticalArrangement = Arrangement.spacedBy(13.dp, Alignment.CenterVertically),
    ) {
        FolderScopeListMenuRow(
            selectedOption = personalLabel,
            selectedText = selectedText,
            onClick = onSelectMyFolders
        )

        FolderScopeListMenuRow(
            selectedOption = sharedLabel,
            selectedText = selectedText,
            onClick = onSelectSharedFolders
        )
    }
}

/**
 * 상단 폴더 목록 메뉴의 개별 항목을 표시하는 컴포저블 함수입니다.
 * 현재 선택된 상태에 따라 아이콘과 텍스트의 강조(색상, 굵기 등) 스타일을 다르게 적용합니다.
 *
 * @param selectedOption 해당 메뉴 항목이 나타내는 옵션의 명칭 (예: "나의 폴더", "공유받은 폴더").
 * @param selectedText 현재 실제로 선택되어 있는 옵션의 명칭.
 * @param onClick 항목이 클릭되었을 때 실행할 콜백 함수. 현재 선택된 옵션과 다를 경우에만 작동합니다.
 *
 * @see FolderScopeListMenuContent
 */
@Composable
private fun FolderScopeListMenuRow(
    selectedOption: String,
    selectedText: String,
    onClick: () -> Unit
){
    val colors = MaterialTheme.linkuColors

    /*
     * 폴더 목록의 개별 항목
     *
     * 구조: [체크 박스 -> 이름]
     * */

    Row(
        modifier = Modifier

            // 가로 전체 사용
            .fillMaxWidth()

            // 체크가 안된 항목만 체크 가능
            .noRippleClickable(
                enabled = selectedOption != selectedText,
                onClick = onClick
            ),

        verticalAlignment = Alignment.CenterVertically
    ) {

        // 맨 앞 여백
        Spacer(modifier = Modifier.width(21.dp))

        // 체크 박스 공간
        Icon(
            painter = painterResource(R.drawable.ic_checked),
            contentDescription = null,
            modifier = Modifier
                .gradientTint(
                    // 선택된 항목은 그라데이션,
                    // 아닌 항목은 체크가 안 보이게 흰색.
                    brush = FolderMenuStyle.checkBrush(selectedOption == selectedText, colors),

                    // 공간 내 로고 부분만 색칠하기 위해 SrcAtop으로 설정
                    blendMode = BlendMode.SrcAtop
                )
        )

        // 체크 박스 공간과 항목명 사이 여백
        Spacer(modifier = Modifier.width(8.dp))

        // 항목명
        Text(
            text = buildAnnotatedString {
                withStyle(FolderMenuStyle.label(selectedOption == selectedText, colors)) {
                    // 항목명 텍스트
                    append(selectedOption)
                }
            },
        )
    }
}

@Preview(name = "나의 폴더 선택", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 180)
@Composable
private fun FolderScopeListMenuPersonalPreview() {
    LinkuPreview {
        FolderScopeListMenuContent(
            isSharedFolders = false,
            personalLabel = "나의 폴더",
            sharedLabel = "공유폴더",
            onSelectMyFolders = {},
            onSelectSharedFolders = {},
        )
    }
}

@Preview(name = "공유폴더 선택", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 180)
@Composable
private fun FolderScopeListMenuSharedPreview() {
    LinkuPreview {
        FolderScopeListMenuContent(
            isSharedFolders = true,
            personalLabel = "나의 폴더",
            sharedLabel = "공유폴더",
            onSelectMyFolders = {},
            onSelectSharedFolders = {},
        )
    }
}
