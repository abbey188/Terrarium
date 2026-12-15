package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CreatureSpeechTest {
    private val sample = SampleData.parse(File("src/main/assets/sample_snapshot.json").readText())

    @Test fun sampleSaysNameMoodHealthAndWhy() {
        val c = CreatureState(Mood.THRIVING, Health.QUEASY, Energy.CALM)
        assertEquals(
            "Pip is thriving: your wallet is up 3.0% today. Health: queasy, 2% of your wallet is in risky tokens. Energy: calm.",
            CreatureSpeech.describe("Pip", c, sample),
        )
    }

    @Test fun momentsComeFirst() {
        val c = CreatureState(Mood.SAD, Health.HEALTHY, Energy.SLEEPY, Moment.FED)
        val s = CreatureSpeech.describe("Mochi", c, sample)
        assertTrue(s.startsWith("Mochi is eating a seed"))
        assertTrue(s.contains("Mochi is sad"))
    }

    @Test fun riskShareMatchesHealthRule() {
        assertEquals(0.02, CreatureRules.riskShare(sample), 1e-9)
        assertEquals(Health.QUEASY, CreatureRules.health(sample))
    }
}
