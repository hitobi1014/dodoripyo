package com.dodoripyo.app.feature.tuner

import org.junit.Assert.assertEquals
import org.junit.Test

class MicPermissionTest {
    @Test
    fun `요청 결과를 상태로 바꾼다`() {
        assertEquals(MicPermission.GRANTED, micPermissionAfterRequest(granted = true, showRationale = false))
        assertEquals(MicPermission.DENIED, micPermissionAfterRequest(granted = false, showRationale = true))
        assertEquals(MicPermission.BLOCKED, micPermissionAfterRequest(granted = false, showRationale = false))
    }
}
