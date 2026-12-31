package com.dodoripyo.app.feature.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.dodoripyo.app.MainActivity
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.Ink
import com.dodoripyo.app.core.designsystem.InkMuted
import com.dodoripyo.app.core.designsystem.LevelMood
import com.dodoripyo.app.core.designsystem.OnAccent
import com.dodoripyo.app.core.designsystem.characterLines
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.core.designsystem.grassColors
import com.dodoripyo.app.core.designsystem.levelBadgeBitmap
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.domain.progress.GrassDay
import kotlinx.coroutines.flow.first

private const val BADGE_WIDTH_PX = 360

/** 넓은 위젯에서 캐릭터가 차지하는 너비. */
private const val CHARACTER_SHARE = 0.32f

/** 위젯 글자 한 줄의 높이. 휴대폰의 글자 크기를 곱해 쓴다. */
private val LineHeight = 20.dp
private val GrassCell = 14.dp
private val ButtonHeight = 40.dp

/** 홈 화면 위젯. 크기에 맞춰 그림을 줄이므로 정확한 크기를 받는다. */
abstract class PracticeWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = widgetUpdater(context).state
        val initial = state.first()
        provideContent {
            val uiState by state.collectAsState(initial)
            Content(uiState)
        }
    }

    @Composable
    abstract fun Content(uiState: WidgetUiState)
}

/** 2×2. 캐릭터와 연속 연습일. */
class SmallWidget : PracticeWidget() {
    @Composable
    override fun Content(uiState: WidgetUiState) = SmallWidgetContent(uiState)
}

/** 4×2. 캐릭터, 오늘의 말, 최근 7일 잔디, [연습 시작]. */
class WideWidget : PracticeWidget() {
    @Composable
    override fun Content(uiState: WidgetUiState) = WideWidgetContent(uiState)
}

@Composable
internal fun SmallWidgetContent(uiState: WidgetUiState) {
    Column(
        modifier = GlanceModifier.widgetCard(LocalContext.current),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Character(uiState, GlanceModifier.fillMaxWidth().defaultWeight())
        Spacer(GlanceModifier.height(DodoSpacing.small))
        StreakText(uiState)
    }
}

@Composable
internal fun WideWidgetContent(uiState: WidgetUiState) {
    val context = LocalContext.current
    val size = LocalSize.current
    // 낮은 위젯에서는 버튼이 잘리지 않게 잔디를 먼저 빼고, 그래도 좁으면 말을 한 줄로 줄인다.
    val line = LineHeight * context.resources.configuration.fontScale
    val textSpace = size.height - DodoSpacing.medium * 2 - line - ButtonHeight
    val showsGrass = textSpace - GrassCell - DodoSpacing.small >= line * 2
    Row(modifier = GlanceModifier.widgetCard(context), verticalAlignment = Alignment.CenterVertically) {
        Character(uiState, GlanceModifier.width(size.width * CHARACTER_SHARE).fillMaxHeight())
        Spacer(GlanceModifier.width(DodoSpacing.medium))
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            StreakText(uiState)
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = characterLines(context.resources, uiState.character, uiState.today).first(),
                    style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp),
                    maxLines = if (textSpace >= line * 2) 2 else 1
                )
            }
            if (showsGrass) {
                WeekGrass(uiState.week, uiState.accent.color)
                Spacer(GlanceModifier.height(DodoSpacing.small))
            }
            PracticeButton(uiState)
        }
    }
}

@Composable
private fun Character(uiState: WidgetUiState, modifier: GlanceModifier) {
    val context = LocalContext.current
    val character = uiState.character
    val mood = if (uiState.isAwake) LevelMood.HAPPY else LevelMood.SLEEPY
    val bitmap = remember(character.icon, character.progress.level, mood) {
        levelBadgeBitmap(context, character.icon, character.progress.level, mood, BADGE_WIDTH_PX)
    }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = context.getString(
            R.string.home_character_level,
            character.progress.level,
            levelIconName(context, character.icon)
        ),
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun StreakText(uiState: WidgetUiState) {
    val context = LocalContext.current
    Text(
        text = if (uiState.streak > 0) {
            context.getString(R.string.widget_streak, uiState.streak)
        } else {
            context.getString(R.string.widget_no_streak)
        },
        style = TextStyle(
            color = ColorProvider(if (uiState.streak > 0) uiState.accent.color else InkMuted),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1
    )
}

@Composable
private fun WeekGrass(week: List<GrassDay>, accent: Color) {
    val colors = grassColors(accent)
    val description = LocalContext.current.getString(R.string.widget_week, week.count { it.minutes > 0 })
    Row(modifier = GlanceModifier.semantics { contentDescription = description }) {
        // Glance의 Row는 자식을 10개까지만 그려서, 칸 사이를 Spacer 대신 여백으로 둔다.
        week.forEach { day ->
            Box(GlanceModifier.padding(end = DodoSpacing.tiny)) {
                Box(GlanceModifier.size(GrassCell).tinted(R.drawable.widget_cell, colors[day.level])) {}
            }
        }
    }
}

@Composable
private fun PracticeButton(uiState: WidgetUiState) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .tinted(R.drawable.widget_button, uiState.accent.color)
            .clickable(actionStartActivity(openApp(context, MainActivity.EXTRA_START_PRACTICE))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = context.getString(if (uiState.isPracticing) R.string.session_continue else R.string.widget_start),
            style = TextStyle(
                color = ColorProvider(OnAccent),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

/** 둥근 바탕. 버튼이 아닌 곳을 누르면 홈이 열린다. */
private fun GlanceModifier.widgetCard(context: Context): GlanceModifier = fillMaxSize()
    .appWidgetBackground()
    .background(ImageProvider(R.drawable.widget_background))
    .clickable(actionStartActivity(openApp(context, MainActivity.EXTRA_OPEN_HOME)))
    .padding(DodoSpacing.medium)

// Android 11 이하에는 cornerRadius가 없어 둥근 도형에 색을 입힌다.
private fun GlanceModifier.tinted(shape: Int, color: Color): GlanceModifier =
    background(ImageProvider(shape), colorFilter = ColorFilter.tint(ColorProvider(color)))

private fun openApp(context: Context, extra: String): Intent = Intent(context, MainActivity::class.java)
    .setAction(extra)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    .putExtra(extra, true)
