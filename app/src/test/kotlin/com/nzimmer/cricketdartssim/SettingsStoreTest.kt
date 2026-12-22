package com.nzimmer.cricketdartssim

import com.nzimmer.cricketdartssim.data.SettingsStore
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.StrategyStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsStoreTest {

    @Test
    fun savedMprInRangeIsKept() {
        assertEquals(3.25, SettingsStore.mprOrDefault(3.25f.toDouble(), 2.5), 0.0)
    }

    @Test
    fun missingOrOutOfRangeMprFallsBackToDefault() {
        assertEquals(2.5, SettingsStore.mprOrDefault(null, 2.5), 0.0)
        assertEquals(2.5, SettingsStore.mprOrDefault(0.0, 2.5), 0.0)
        assertEquals(2.5, SettingsStore.mprOrDefault(9.0, 2.5), 0.0)
    }

    @Test
    fun bullModeReadsByNameElseDefault() {
        assertEquals(BullMode.FULL_BULL, SettingsStore.bullOrDefault("FULL_BULL", BullMode.SPLIT_BULL))
        assertEquals(BullMode.SPLIT_BULL, SettingsStore.bullOrDefault("nope", BullMode.SPLIT_BULL))
        assertEquals(BullMode.SPLIT_BULL, SettingsStore.bullOrDefault(null, BullMode.SPLIT_BULL))
    }

    @Test
    fun botStyleReadsByNameElseProOptimal() {
        assertEquals(StrategyStyle.STRICT_CLOSER, SettingsStore.styleOrDefault("STRICT_CLOSER", StrategyStyle.PRO_OPTIMAL))
        assertEquals(StrategyStyle.PRO_OPTIMAL, SettingsStore.styleOrDefault("nope", StrategyStyle.PRO_OPTIMAL))
        assertEquals(StrategyStyle.PRO_OPTIMAL, SettingsStore.styleOrDefault(null, StrategyStyle.PRO_OPTIMAL))
    }
}
