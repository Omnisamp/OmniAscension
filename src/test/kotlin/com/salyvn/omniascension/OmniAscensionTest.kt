package com.salyvn.omniascension

import com.salyvn.omniascension.bloodpact.BloodPactModule
import com.salyvn.omniascension.config.MilestoneType
import com.salyvn.omniascension.config.RelicAbilityType
import com.salyvn.omniascension.insignia.InsigniaModule
import com.salyvn.omniascension.relic.RelicModule
import com.salyvn.omniascension.stattome.StatTomeModule
import com.salyvn.omniascension.store.AscensionPlayerStore
import com.salyvn.omniascension.util.TextUtil
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OmniAscensionTest {

    @Test
    fun insigniaMilestoneThresholdEvaluatesCleanly() {
        assertFalse(InsigniaModule.evaluateMilestoneUnlock(24, 25))
        assertTrue(InsigniaModule.evaluateMilestoneUnlock(25, 25))
        assertTrue(InsigniaModule.evaluateMilestoneUnlock(100, 25))
        assertFalse(InsigniaModule.evaluateMilestoneUnlock(5, 0))
        assertEquals(MilestoneType.MOB_KILLS, MilestoneType.parse("mob_kills"))
        assertEquals(MilestoneType.MANUAL, MilestoneType.parse("unknown_type"))
    }

    @Test
    fun bloodPactPenaltyClampAndLifestealMath() {
        assertEquals(8.0, BloodPactModule.clampHealthPenalty(20.0, 8.0), 1e-6)
        assertEquals(18.0, BloodPactModule.clampHealthPenalty(20.0, 25.0), 1e-6)
        assertEquals(0.0, BloodPactModule.clampHealthPenalty(20.0, -4.0), 1e-6)

        assertEquals(12.0, BloodPactModule.calculateLifestealHealth(10.0, 16.0, 10.0, 0.20), 1e-6)
        assertEquals(16.0, BloodPactModule.calculateLifestealHealth(15.5, 16.0, 10.0, 0.20), 1e-6)
        assertEquals(10.0, BloodPactModule.calculateLifestealHealth(10.0, 16.0, 0.0, 0.20), 1e-6)
    }

    @Test
    fun relicChargeConsumptionAndKillRechargeBounds() {
        assertEquals(4, RelicModule.consumeCharge(5, 5))
        assertEquals(0, RelicModule.consumeCharge(0, 5))
        assertEquals(4, RelicModule.rechargeCharges(3, 1, 5))
        assertEquals(5, RelicModule.rechargeCharges(4, 3, 5))
        assertEquals(RelicAbilityType.GROUND_SLAM, RelicAbilityType.parse("ground_slam"))
        assertEquals(RelicAbilityType.DASH, RelicAbilityType.parse("invalid"))
    }

    @Test
    fun statTomeCapEnforcesCeiling() {
        assertEquals(1.0, StatTomeModule.applyCappedIncrease(0.0, 1.0, 10.0)!!, 1e-6)
        assertEquals(10.0, StatTomeModule.applyCappedIncrease(9.5, 1.0, 10.0)!!, 1e-6)
        assertNull(StatTomeModule.applyCappedIncrease(10.0, 1.0, 10.0))
    }

    @Test
    fun loadoutSlotArrayLengthMatchesFullPlayerInventory() {
        assertEquals(41, AscensionPlayerStore.LOADOUT_SLOT_COUNT)
        val decoded = AscensionPlayerStore.decodeItems(List(41) { "" })
        assertEquals(41, decoded.size)
        assertTrue(decoded.all { it == null })
    }

    @Test
    fun textUtilFormatsDecimalsAndStripsLegacyColors() {
        assertEquals("5", TextUtil.formatDecimal(5.0))
        assertEquals("1.25", TextUtil.formatDecimal(1.25))
        assertEquals("Crimson Edge", TextUtil.strip("&cCrimson &fEdge"))
    }
}
