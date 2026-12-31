package com.dodoripyo.app.core.designsystem

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** 이 앱의 알림이 켜져 있는지와 켜는 방법. */
class NotificationAccess(val isEnabled: Boolean, val request: () -> Unit, val openSettings: () -> Unit)

/** 권한 창이나 휴대폰 설정에서 돌아오면 다시 확인한다. */
@Composable
fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    var isEnabled by remember { mutableStateOf(areNotificationsEnabled(context)) }
    LifecycleResumeEffect(context) {
        isEnabled = areNotificationsEnabled(context)
        onPauseOrDispose {}
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        isEnabled = areNotificationsEnabled(context)
    }
    return NotificationAccess(
        isEnabled = isEnabled,
        request = {
            // 12 이하에는 권한 창이 없고, 이미 두 번 거절했으면 창 없이 거절로 끝난다.
            if (!isEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        openSettings = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            // 이 화면이 없는 기기에서는 예외를 던진다.
            runCatching { context.startActivity(intent) }
        }
    )
}

private fun areNotificationsEnabled(context: Context) =
    NotificationManagerCompat.from(context).areNotificationsEnabled()
