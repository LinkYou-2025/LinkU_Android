package com.linku.link.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.domain.model.link.Situation
import com.linku.core.domain.model.link.SituationId
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors

@Composable
fun LinkDetailSituationDropdown(
    situations: List<Situation>,
    selectedSituation: Situation?,
    onSituationClick: (Situation) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.linkuColors
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.white)
            .heightIn(max = 264.dp),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 38.dp),
        ) {
            situations.forEach { situation ->
                val isSelected = situation.id == selectedSituation?.id

                Text(
                    text = situation.tagName,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) {
                        FontWeight.Medium
                    } else {
                        FontWeight.Normal
                    },
                    color = if (isSelected) {
                        colors.blue[200]
                    } else {
                        colors.gray[800]
                    },
                    modifier = Modifier
                        .noRippleClickable {
                            onSituationClick(situation)
                        }
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                )
            }
        }

        LinkDetailDropdownScrollbar(
            scrollState = scrollState,
            topInset = 12.dp,
            bottomInset = 12.dp,
        )
    }
}

@Preview(showBackground = false)
@Composable
fun PreviewLinkDetailSituationDropdown() {
    ThemeProvider {
        val situations = listOf(
            Situation(SituationId.OFFICE_TREND_CHECK, "트렌드 확인"),
            Situation(SituationId.UNIVERSITY_COMMUTE, "통학 중"),
            Situation(SituationId.UNIVERSITY_ASSIGNMENT, "과제 중"),
            Situation(SituationId.UNIVERSITY_SHOPPING, "쇼핑 중"),
            Situation(SituationId.UNIVERSITY_DATE, "데이트 중"),
            Situation(SituationId.UNIVERSITY_PART_TIME_JOB, "알바 전")
        )

        LinkDetailSituationDropdown(
            situations = situations,
            selectedSituation = situations.firstOrNull { it.tagName == "통학 중" },
            onSituationClick = { }
        )
    }
}
