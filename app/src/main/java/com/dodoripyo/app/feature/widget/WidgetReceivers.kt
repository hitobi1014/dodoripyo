package com.dodoripyo.app.feature.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** 위젯을 놓거나 치울 때와 재부팅한 뒤에 시스템이 부른다. */
abstract class PracticeWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        widgetUpdater(context).refresh()
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        widgetUpdater(context).refresh()
    }
}

class SmallWidgetReceiver : PracticeWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallWidget()
}

class WideWidgetReceiver : PracticeWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WideWidget()
}

/** 자정 알람과 시각·시간대 변경을 받아 위젯의 "오늘"을 다시 맞춘다. */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = widgetUpdater(context).refresh()

    companion object {
        const val ACTION_MIDNIGHT = "com.dodoripyo.app.action.WIDGET_MIDNIGHT"
    }
}
