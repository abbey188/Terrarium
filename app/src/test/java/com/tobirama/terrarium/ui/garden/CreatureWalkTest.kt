package com.tobirama.terrarium.ui.garden

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatureWalkTest {
    @Test fun reduceMotionStandsStill() {
        for (i in 0..240) assertEquals(0f, CreatureWalk.dx(i / 10f, still = true))
    }

    @Test fun strollStaysOnTheGroundAndInWholeSteps() {
        var moved = false
        for (i in 0..480) {
            val dx = CreatureWalk.dx(i / 10f, still = false)
            assertTrue(dx in CreatureWalk.LEFT..CreatureWalk.RIGHT)
            assertEquals(dx, kotlin.math.floor(dx))
            if (dx != 0f) moved = true
        }
        assertTrue(moved)
    }

    @Test fun asleepStandsStill() {
        for (i in 0..240) assertEquals(0f, CreatureWalk.dx(i / 10f, still = false, asleep = true))
        val sleepy = com.tobirama.terrarium.ui.creature.lookOf(
            com.tobirama.terrarium.domain.Mood.CONTENT, com.tobirama.terrarium.domain.Health.HEALTHY,
            com.tobirama.terrarium.domain.Energy.SLEEPY, null,
        )
        assertTrue(sleepy.zzz) // Zzz and the slow breathing stay; only the stroll stops
        assertEquals(com.tobirama.terrarium.ui.creature.BodyAnim.SLEEP, sleepy.anim)
    }

    @Test fun loopsBackToHome() {
        assertEquals(0f, CreatureWalk.dx(0f, false))
        assertEquals(0f, CreatureWalk.dx(CreatureWalk.CYCLE - 0.1f, false))
    }
}
