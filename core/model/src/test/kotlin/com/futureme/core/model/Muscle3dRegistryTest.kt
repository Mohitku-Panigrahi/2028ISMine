package com.futureme.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Muscle3dRegistryTest {

    @Test
    fun `registry contains all 177 unique structures across 15 anatomical regions`() {
        assertEquals(177, Muscle3dRegistry.allStructures.size)
        assertEquals(177, Muscle3dRegistry.byId.size)
        assertEquals(15, Muscle3dRegistry.regions.size)
    }

    @Test
    fun `all 12 workout body zones map to distinct GLB structures`() {
        BodyZone.entries.forEach { zone ->
            val mapped = Muscle3dRegistry.musclesForZone(zone)
            assertTrue("Expected structures mapped to $zone", mapped.size >= 2)
        }
        assertEquals(BodyZone.CHEST, Muscle3dRegistry.mapStructureToBodyZone("pectoralis-major"))
        assertEquals(BodyZone.UPPER_BACK, Muscle3dRegistry.mapStructureToBodyZone("latissimus-dorsi"))
        assertEquals(BodyZone.QUADRICEPS, Muscle3dRegistry.mapStructureToBodyZone("rectus-femoris"))
        assertEquals(BodyZone.HAMSTRINGS, Muscle3dRegistry.mapStructureToBodyZone("biceps-femoris"))
        assertEquals(BodyZone.CALVES, Muscle3dRegistry.mapStructureToBodyZone("gastrocnemius"))
    }

    @Test
    fun `ancillary and unknown structures never silently default to chest`() {
        assertNull(Muscle3dRegistry.mapStructureToBodyZone("zygomaticus-major"))
        assertNull(Muscle3dRegistry.mapStructureToBodyZone("sternocleidomastoid"))
        assertNull(Muscle3dRegistry.mapStructureToBodyZone("diaphragm"))
        assertNull(Muscle3dRegistry.mapStructureToBodyZone("dorsal-interossei-hand"))
        assertNull(Muscle3dRegistry.mapStructureToBodyZone("unknown-unregistered-mesh"))
    }

    @Test
    fun `default camera direction splits anterior and posterior workout zones accurately`() {
        assertTrue(Muscle3dRegistry.isDefaultFrontZone(BodyZone.CHEST))
        assertTrue(Muscle3dRegistry.isDefaultFrontZone(BodyZone.ABS))
        assertTrue(Muscle3dRegistry.isDefaultFrontZone(BodyZone.QUADRICEPS))
        assertFalse(Muscle3dRegistry.isDefaultFrontZone(BodyZone.UPPER_BACK))
        assertFalse(Muscle3dRegistry.isDefaultFrontZone(BodyZone.GLUTES))
        assertFalse(Muscle3dRegistry.isDefaultFrontZone(BodyZone.HAMSTRINGS))
    }

    @Test
    fun `world half extent matches manifest and srgb converts accurately to linear rgb`() {
        assertEquals(3.30f, Muscle3dRegistry.MANIFEST_WORLD_HALF_EXTENT_METERS, 0.001f)
        val mid = Muscle3dRegistry.srgbToLinearRgb(0.5f, 1.0f, 0.0f)
        assertEquals(0.2176f, mid[0], 0.005f)
        assertEquals(1.0f, mid[1], 0.0001f)
        assertEquals(0.0f, mid[2], 0.0001f)
    }
}
