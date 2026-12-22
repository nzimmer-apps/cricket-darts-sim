package com.nzimmer.cricketdartssim.data

import android.content.SharedPreferences
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.StrategyStyle

/** MPR, bull mode and coach settings remembered between launches. */
data class SavedSettings(
    val advisorMyMpr: Double = 2.50,
    val advisorOpponentMpr: Double = 2.50,
    val advisorBullMode: BullMode = BullMode.SPLIT_BULL,
    val botMpr: Double = 2.50,
    val coachMpr: Double = 2.50,
    val showLiveCoach: Boolean = true,
    val botBullMode: BullMode = BullMode.SPLIT_BULL,
    val botStyle: StrategyStyle = StrategyStyle.PRO_OPTIMAL,
    val simPlayerMpr: Double = 2.75,
    val simOpponentMpr: Double = 2.75,
    val simBullMode: BullMode = BullMode.SPLIT_BULL
)

/** Stores [SavedSettings] in on-device SharedPreferences. */
class SettingsStore(private val prefs: SharedPreferences) {

    fun load(): SavedSettings {
        val d = SavedSettings()
        return SavedSettings(
            advisorMyMpr = mpr("advisorMyMpr", d.advisorMyMpr),
            advisorOpponentMpr = mpr("advisorOpponentMpr", d.advisorOpponentMpr),
            advisorBullMode = bull("advisorBullMode", d.advisorBullMode),
            botMpr = mpr("botMpr", d.botMpr),
            coachMpr = mpr("coachMpr", d.coachMpr),
            showLiveCoach = prefs.getBoolean("showLiveCoach", d.showLiveCoach),
            botBullMode = bull("botBullMode", d.botBullMode),
            botStyle = styleOrDefault(prefs.getString("botStyle", null), d.botStyle),
            simPlayerMpr = mpr("simPlayerMpr", d.simPlayerMpr),
            simOpponentMpr = mpr("simOpponentMpr", d.simOpponentMpr),
            simBullMode = bull("simBullMode", d.simBullMode)
        )
    }

    fun save(s: SavedSettings) {
        prefs.edit()
            .putFloat("advisorMyMpr", s.advisorMyMpr.toFloat())
            .putFloat("advisorOpponentMpr", s.advisorOpponentMpr.toFloat())
            .putString("advisorBullMode", s.advisorBullMode.name)
            .putFloat("botMpr", s.botMpr.toFloat())
            .putFloat("coachMpr", s.coachMpr.toFloat())
            .putBoolean("showLiveCoach", s.showLiveCoach)
            .putString("botBullMode", s.botBullMode.name)
            .putString("botStyle", s.botStyle.name)
            .putFloat("simPlayerMpr", s.simPlayerMpr.toFloat())
            .putFloat("simOpponentMpr", s.simOpponentMpr.toFloat())
            .putString("simBullMode", s.simBullMode.name)
            .apply()
    }

    private fun mpr(key: String, default: Double): Double =
        mprOrDefault(if (prefs.contains(key)) prefs.getFloat(key, 0f).toDouble() else null, default)

    private fun bull(key: String, default: BullMode): BullMode =
        bullOrDefault(prefs.getString(key, null), default)

    companion object {
        const val PREFS_NAME = "cricket_settings"

        /** A saved MPR is used only if it's in the app's 1.00–5.00 range; rounded to 2 places (float storage). */
        fun mprOrDefault(value: Double?, default: Double): Double =
            if (value != null && value in 1.0..5.0) Math.round(value * 100) / 100.0 else default

        fun bullOrDefault(name: String?, default: BullMode): BullMode =
            BullMode.entries.firstOrNull { it.name == name } ?: default

        fun styleOrDefault(name: String?, default: StrategyStyle): StrategyStyle =
            StrategyStyle.entries.firstOrNull { it.name == name } ?: default
    }
}
