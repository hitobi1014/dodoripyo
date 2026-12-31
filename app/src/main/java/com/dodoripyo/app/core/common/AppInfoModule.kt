package com.dodoripyo.app.core.common

import android.content.Context
import android.os.Build
import com.dodoripyo.app.domain.model.AppInfo
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppInfoModule {
    @Provides
    fun provideAppInfo(@ApplicationContext context: Context) = AppInfo(
        appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
        osVersion = "Android ${Build.VERSION.RELEASE}",
        device = "${Build.MANUFACTURER} ${Build.MODEL}"
    )
}
