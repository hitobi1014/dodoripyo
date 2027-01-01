package com.dodoripyo.app.core.designsystem

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

const val MIC_PERMISSION = Manifest.permission.RECORD_AUDIO

enum class MicPermission {
    /** 아직 묻지 않았거나 묻는 중. */
    UNKNOWN,
    GRANTED,

    /** 거부했지만 다시 물을 수 있다. */
    DENIED,

    /** 다시 묻지 않음. 앱 설정에서만 켤 수 있다. */
    BLOCKED
}

/** 권한 요청의 결과를 상태로 바꾼다. */
fun micPermissionAfterRequest(granted: Boolean, showRationale: Boolean): MicPermission = when {
    granted -> MicPermission.GRANTED
    showRationale -> MicPermission.DENIED
    else -> MicPermission.BLOCKED
}

fun Context.hasMicPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, MIC_PERMISSION) == PackageManager.PERMISSION_GRANTED

/** 한 번 거부해서 왜 필요한지 알려 줄 때인지. */
fun Context.shouldExplainMicPermission(): Boolean =
    findActivity()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, MIC_PERMISSION) } ?: false

fun Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}

private fun Context.findActivity(): Activity? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()
