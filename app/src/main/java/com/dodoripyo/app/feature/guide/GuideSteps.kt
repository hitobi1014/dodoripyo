package com.dodoripyo.app.feature.guide

import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.domain.model.Guide

/** 안내 한 장. [target]이 없으면 화면 가운데에 띄운다. */
data class GuideStep(val title: Int, val body: Int, val target: CoachTarget? = null)

/** 안내할 순서. 화면에 없는 자리는 건너뛴다. */
val Guide.steps: List<GuideStep>
    get() = when (this) {
        Guide.LOG -> listOf(
            GuideStep(R.string.guide_log_welcome, R.string.guide_log_welcome_body),
            GuideStep(R.string.guide_log_start, R.string.guide_log_start_body, CoachTarget.LOG_START),
            GuideStep(R.string.guide_log_grass, R.string.guide_log_grass_body, CoachTarget.LOG_GRASS),
            GuideStep(R.string.guide_log_recent, R.string.guide_log_recent_body, CoachTarget.LOG_RECENT),
            GuideStep(R.string.guide_log_tabs, R.string.guide_log_tabs_body, CoachTarget.BOTTOM_BAR)
        )

        Guide.LIBRARY -> listOf(
            GuideStep(R.string.guide_library_tabs, R.string.guide_library_tabs_body, CoachTarget.LIBRARY_SEGMENTS),
            GuideStep(R.string.guide_library_folders, R.string.guide_library_folders_body, CoachTarget.LIBRARY_FOLDERS),
            GuideStep(R.string.guide_library_filter, R.string.guide_library_filter_body, CoachTarget.LIBRARY_FILTER),
            GuideStep(R.string.guide_library_add, R.string.guide_library_add_body, CoachTarget.LIBRARY_ADD)
        )
    }

/** 이 자리가 나타나면 화면이 다 그려진 것이라 안내를 시작한다. */
val Guide.anchor: CoachTarget
    get() = when (this) {
        Guide.LOG -> CoachTarget.LOG_RECENT
        Guide.LIBRARY -> CoachTarget.LIBRARY_FILTER
    }
