package com.dodoripyo.app.core.common

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/** 연습 시간과 날짜 계산에 쓰는 기기 시간대의 시계. 테스트는 가짜 시계로 바꾼다. */
@Module
@InstallIn(SingletonComponent::class)
object ClockModule {
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
