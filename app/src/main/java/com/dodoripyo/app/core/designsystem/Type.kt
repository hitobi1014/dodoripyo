package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dodoripyo.app.R

/** 제목과 숫자 전용. 긴 문장에는 쓰지 않는다. */
val JuaFontFamily = FontFamily(Font(R.font.jua_regular, FontWeight.Normal))

/** 가변 글꼴 한 파일에서 Regular, Medium, Bold만 뽑아 쓴다. */
val NotoSansKrFontFamily = FontFamily(
    notoSansKr(FontWeight.Normal),
    notoSansKr(FontWeight.Medium),
    notoSansKr(FontWeight.Bold)
)

@OptIn(ExperimentalTextApi::class)
private fun notoSansKr(weight: FontWeight) = Font(
    resId = R.font.noto_sans_kr,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

private fun jua(size: Int, lineHeight: Int) = TextStyle(
    fontFamily = JuaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = lineHeight.sp
)

private fun noto(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = NotoSansKrFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp
)

// docs/ui-guide.md 3. 글꼴을 Material3 슬롯에 대응시킨다.
val Typography = Typography(
    displayLarge = jua(96, 104), // display: 메트로놈 BPM
    displayMedium = jua(120, 128), // displayNote: 튜너 음 이름
    headlineMedium = jua(28, 36), // headline: 화면 제목
    headlineSmall = jua(26, 34), // headline: 항목 이름
    titleLarge = jua(24, 32), // number: 타이머, 레벨, 요약 숫자
    titleMedium = jua(20, 28), // number
    titleSmall = noto(15, 22, FontWeight.Bold), // 섹션 제목
    bodyLarge = noto(16, 24, FontWeight.Normal),
    bodyMedium = noto(14, 22, FontWeight.Normal), // 본문, 목록
    bodySmall = noto(12, 18, FontWeight.Normal),
    labelLarge = noto(14, 20, FontWeight.Medium),
    labelMedium = noto(13, 18, FontWeight.Medium), // 탭 이름
    labelSmall = noto(12, 16, FontWeight.Medium)
)
