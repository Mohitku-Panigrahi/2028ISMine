package com.futureme.core.data.repository

import com.futureme.core.model.ActivityCategory
import com.futureme.core.model.EvidenceTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4TechniqueLibraryTest {

    @Test
    fun `all curated techniques include citations, limitations, and honest caveats`() = runTest {
        val repo = CuratedTechniqueRepository()
        val items = repo.observeTechniques().first()

        assertTrue(items.size >= 8)
        assertTrue(items.all { it.citation.isNotBlank() && it.limitations.isNotBlank() && it.safeInstructions.isNotBlank() })
        assertTrue(items.any { it.evidenceTier == EvidenceTier.STRONG_EVIDENCE })
        assertTrue(items.any { it.evidenceTier == EvidenceTier.PROMISING_LIMITED })
        assertTrue(items.any { it.evidenceTier == EvidenceTier.EXPERIMENTAL_PERSONAL })

        val facial = items.first { it.category == ActivityCategory.FACIAL_EXERCISE }
        assertTrue(facial.limitations.contains("bone structure", ignoreCase = true))

        val cognitive = items.first { it.category == ActivityCategory.COGNITIVE_CHESS }
        assertTrue(cognitive.limitations.contains("near-transfer", ignoreCase = true))
    }
}
