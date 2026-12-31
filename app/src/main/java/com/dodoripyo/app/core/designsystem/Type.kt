package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dodoripyo.app.R

val PretendardFontFamily = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_medium, FontWeight.Medium),
    Font(R.font.pretendard_bold, FontWeight.Bold)
)

/** 숫자와 영문 표기 전용. 한글이 없다. */
@OptIn(ExperimentalTextApi::class)
val SpaceGroteskFontFamily = FontFamily(
    Font(
        resId = R.font.space_grotesk,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Bold.weight))
    )
)

private val asciiRun = Regex("[!-~]+")

/** [text]의 숫자·영문만 Space Grotesk로 바꾼다. 한글은 원래 글꼴을 쓴다. */
fun numberText(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    asciiRun.findAll(text).forEach {
        addStyle(SpanStyle(fontFamily = SpaceGroteskFontFamily), it.range.first, it.range.last + 1)
    }
}

private fun style(size: Int, lineHeight: Int, weight: FontWeight, family: FontFamily = PretendardFontFamily) =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)

private fun number(size: Int, lineHeight: Int) = style(size, lineHeight, FontWeight.Bold, SpaceGroteskFontFamily)

private fun bold(size: Int, lineHeight: Int) = style(size, lineHeight, FontWeight.Bold)

/** 크게 치는 숫자(시각, 연습 시간). Material3 슬롯에 맞는 크기가 없어 따로 둔다. */
val NumberInputStyle = number(48, 56)

// docs/ui-guide.md 3. 글꼴을 Material3 슬롯에 대응시킨다.
val Typography = Typography(
    displayLarge = number(96, 104), // 메트로놈 BPM, 얻은 XP
    displayMedium = number(120, 128), // 튜너 음 이름
    displaySmall = number(72, 76), // 구간이 있는 곡의 메트로놈 BPM
    headlineMedium = bold(26, 34), // 화면 제목
    headlineSmall = bold(24, 32), // 항목 이름
    titleLarge = bold(22, 30), // 타이머, 레벨, 요약 숫자
    titleMedium = bold(18, 26),
    titleSmall = bold(15, 22), // 섹션 제목
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 22, FontWeight.Normal), // 본문, 목록
    bodySmall = style(12, 18, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(13, 18, FontWeight.Medium), // 탭 이름
    labelSmall = style(12, 16, FontWeight.Medium)
)
