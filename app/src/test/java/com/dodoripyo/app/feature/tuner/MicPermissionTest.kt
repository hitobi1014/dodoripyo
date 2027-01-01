package com.dodoripyo.app.feature.tuner

import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.micPermissionAfterRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class MicPermissionTest {
    @Test
    fun `요청 결과를 상태로 바꾼다`() {
        assertEquals(MicPermission.GRANTED, micPermissionAfterRequest(granted = true, showRationale = false))
        assertEquals(MicPermission.DENIED, micPermissionAfterRequest(granted = false, showRationale = true))
        assertEquals(MicPermission.BLOCKED, micPermissionAfterRequest(granted = false, showRationale = false))
    }

    @Test
    fun `권한이 있고 마이크가 열렸을 때만 듣는 중이다`() {
        val listening = TunerUiState(permission = MicPermission.GRANTED)

        assertEquals(true, listening.isListening)
        assertEquals(false, listening.copy(micFailed = true).isListening)
        assertEquals(false, listening.copy(permission = MicPermission.DENIED).isListening)
    }
}
