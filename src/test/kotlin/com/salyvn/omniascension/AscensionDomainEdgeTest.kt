package com.salyvn.omniascension

import com.salyvn.omniascension.bloodpact.BloodPactModule
import com.salyvn.omniascension.config.MilestoneType
import com.salyvn.omniascension.insignia.InsigniaModule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AscensionDomainEdgeTest {

    @Test
    fun insigniaMilestonesRequirePositiveThresholds() {
        assertFalse(InsigniaModule.evaluateMilestoneUnlock(0, 0))
        assertFalse(InsigniaModule.evaluateMilestoneUnlock(10, -5))
        assertFalse(InsigniaModule.evaluateMilestoneUnlock(99, 100))
        assertTrue(InsigniaModule.evaluateMilestoneUnlock(100, 100))
        assertTrue(InsigniaModule.evaluateMilestoneUnlock(500, 100))
    }

    @Test
    fun bloodPactHealthPenaltyNeverDropsPlayerBelowSafeFloor() {
        assertEquals(0.0, BloodPactModule.clampHealthPenalty(20.0, 0.0), 1e-6)
        assertEquals(0.0, BloodPactModule.clampHealthPenalty(20.0, -4.0), 1e-6)
        assertEquals(10.0, BloodPactModule.clampHealthPenalty(20.0, 10.0), 1e-6)
        assertEquals(18.0, BloodPactModule.clampHealthPenalty(20.0, 40.0), 1e-6)
    }

    @Test
    fun milestoneTypeParserFallsBackDeterministically() {
        assertEquals(MilestoneType.MOB_KILLS, MilestoneType.parse("MOB_KILLS"))
        assertEquals(MilestoneType.MANUAL, MilestoneType.parse("invalid_entry"))
    }
}
