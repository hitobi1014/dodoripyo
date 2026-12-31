package com.dodoripyo.app.feature.guide

import com.dodoripyo.app.domain.model.Guide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideStepsTest {
    @Test
    fun `안내를 시작하는 자리는 그 안내가 설명하는 자리다`() {
        Guide.entries.forEach { guide -> assertTrue(guide.anchor in guide.steps.mapNotNull { it.target }) }
    }

    @Test
    fun `같은 자리를 두 번 설명하지 않는다`() {
        Guide.entries.forEach { guide ->
            val targets = guide.steps.mapNotNull { it.target }
            assertEquals(targets.distinct(), targets)
        }
    }
}
