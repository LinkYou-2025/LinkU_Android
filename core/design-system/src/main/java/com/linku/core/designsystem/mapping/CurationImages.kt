package com.linku.core.designsystem.mapping

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.linku.core.designsystem.R

/** 월간 큐레이션의 숫자입니다. 1월부터 12월까지의 범위를 벗어나면 투명하게 표시합니다. */
@Composable
fun resolveMonthNumberIcon(month: Int): Painter =
    monthNumberResOrNull(month)?.let { painterResource(it) } ?: ColorPainter(Color.Transparent)

@DrawableRes
internal fun monthNumberResOrNull(month: Int): Int? = when (month) {
    1 -> R.drawable.ic_monthly_number_one
    2 -> R.drawable.ic_monthly_number_two
    3 -> R.drawable.ic_monthly_number_three
    4 -> R.drawable.ic_monthly_number_four
    5 -> R.drawable.ic_monthly_number_five
    6 -> R.drawable.ic_monthly_number_six
    7 -> R.drawable.ic_monthly_number_seven
    8 -> R.drawable.ic_monthly_number_eight
    9 -> R.drawable.ic_monthly_number_nine
    10 -> R.drawable.ic_monthly_number_ten
    11 -> R.drawable.ic_monthly_number_eleven
    12 -> R.drawable.ic_monthly_number_twelve
    else -> null
}

/**
 * 첫 세 페이지의 고정 배경입니다. 월간 카드에서 [month]가 범위를 벗어나면 12월을 사용합니다.
 * 고정 배경이 없는 [page]에서는 화면이 원격 이미지와 대체 이미지를 선택하도록 null을 반환합니다.
 */
@DrawableRes
fun curationCardImageResOrNull(page: Int, month: Int): Int? = when (page) {
    0 -> monthlyCurationImageRes(month)
    1 -> R.drawable.img_curation_keyword
    2 -> R.drawable.img_curation_remind
    else -> null
}

@DrawableRes
private fun monthlyCurationImageRes(month: Int): Int = when (month) {
    1 -> R.drawable.img_monthly_curation_jan
    2 -> R.drawable.img_monthly_curation_feb
    3 -> R.drawable.img_monthly_curation_mar
    4 -> R.drawable.img_monthly_curation_apr
    5 -> R.drawable.img_monthly_curation_may
    6 -> R.drawable.img_monthly_curation_jun
    7 -> R.drawable.img_monthly_curation_jul
    8 -> R.drawable.img_monthly_curation_aug
    9 -> R.drawable.img_monthly_curation_sep
    10 -> R.drawable.img_monthly_curation_oct
    11 -> R.drawable.img_monthly_curation_nov
    else -> R.drawable.img_monthly_curation_dec
}
