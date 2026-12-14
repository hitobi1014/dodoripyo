package com.dodoripyo.app.feature.settings

/** 화면이 한 번만 처리할 일. */
sealed interface SettingsEffect {
    /** 저장할 위치를 고르는 창을 연다. */
    data class PickBackupFile(val fileName: String) : SettingsEffect

    data object PickImportFile : SettingsEffect

    data class Message(val text: Int) : SettingsEffect

    /** 데이터가 바뀌었으니 기록 홈으로 돌아간다. */
    data class Imported(val text: Int) : SettingsEffect
}
