package com.example.strikezone.engine

import android.content.Context
import android.content.SharedPreferences
import com.example.strikezone.model.BotDifficulty
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.GameSettings
import com.example.strikezone.model.GraphicsQuality
import com.example.strikezone.model.HudControlId
import com.example.strikezone.model.HudControlPlacement
import com.example.strikezone.model.HudLayoutConfig
import com.example.strikezone.model.MapId
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.SkinId
import com.example.strikezone.model.WeaponId
import org.json.JSONObject

internal data class SavedLoadoutData(
    val slot0Weapon: WeaponId = WeaponId.M4A1,
    val slot1Weapon: WeaponId = WeaponId.AWP,
    val activeLobbySlot: Int = 0,
    val selectedWeapon: WeaponId = WeaponId.M4A1,
    val selectedMelee: MeleeId = MeleeId.KNIFE,
    val lobbyShowcaseMode: String = "gun",
    val selectedSkin: SkinId = SkinId.MATTE_BLACK,
    val selectedMap: MapId = MapId.NUKETOWN,
    val selectedMode: GameMode = GameMode.TDM,
    val muted: Boolean = false
)

internal class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("strikezone_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SETTINGS = "strikezone_settings_v1"
        private const val KEY_HUD_LAYOUT = "strikezone_hud_layout_v1"
        private const val KEY_LOADOUT = "strikezone_loadout_v1"
    }

    fun loadSettings(): GameSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return defaultSettings()
        return try {
            val obj = JSONObject(raw)
            val gq = GraphicsQuality.fromId(obj.optString("graphicsQuality")) ?: GraphicsQuality.HIGH
            val diff = BotDifficulty.fromId(obj.optString("botDifficulty")) ?: BotDifficulty.NORMAL
            val rawFps = obj.optInt("targetFps", 60)
            val fps = if (rawFps in GameConstants.FPS_OPTIONS) rawFps else 60
            val sens = Math3D.clamp(obj.optDouble("sensitivity", 4.8).toFloat(), 1f, 10f)
            val autoAds = obj.optBoolean("autoAdsOnFire", false)
            GameSettings(
                graphicsQuality = gq,
                targetFps = fps,
                sensitivity = sens,
                botDifficulty = diff,
                autoAdsOnFire = autoAds
            )
        } catch (_: Exception) {
            defaultSettings()
        }
    }

    fun saveSettings(s: GameSettings) {
        try {
            val obj = JSONObject()
                .put("graphicsQuality", s.graphicsQuality.id)
                .put("targetFps", s.targetFps)
                .put("sensitivity", s.sensitivity.toDouble())
                .put("botDifficulty", s.botDifficulty.id)
                .put("autoAdsOnFire", s.autoAdsOnFire)
            prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
        } catch (_: Exception) {
        }
    }

    fun loadHudLayout(): HudLayoutConfig {
        val base = GameConstants.DEFAULT_HUD_LAYOUT.toMutableMap()
        val raw = prefs.getString(KEY_HUD_LAYOUT, null) ?: return base
        return try {
            val obj = JSONObject(raw)
            for (id in HudControlId.entries) {
                val p = obj.optJSONObject(id.id) ?: continue
                val def = base.getValue(id)
                base[id] = HudControlPlacement(
                    xPct = Math3D.clamp(p.optDouble("xPct", def.xPct.toDouble()).toFloat(), 4f, 96f),
                    yPct = Math3D.clamp(p.optDouble("yPct", def.yPct.toDouble()).toFloat(), 8f, 95f),
                    scale = Math3D.clamp(p.optDouble("scale", def.scale.toDouble()).toFloat(), 0.65f, 1.5f)
                )
            }
            base
        } catch (_: Exception) {
            base
        }
    }

    fun saveHudLayout(layout: HudLayoutConfig) {
        try {
            val root = JSONObject()
            for (id in HudControlId.entries) {
                val p = layout[id] ?: GameConstants.DEFAULT_HUD_LAYOUT.getValue(id)
                root.put(
                    id.id,
                    JSONObject()
                        .put("xPct", p.xPct.toDouble())
                        .put("yPct", p.yPct.toDouble())
                        .put("scale", p.scale.toDouble())
                )
            }
            prefs.edit().putString(KEY_HUD_LAYOUT, root.toString()).apply()
        } catch (_: Exception) {
        }
    }

    fun loadLoadoutState(): SavedLoadoutData {
        val raw = prefs.getString(KEY_LOADOUT, null) ?: return SavedLoadoutData()
        return try {
            val obj = JSONObject(raw)
            val slot0 = WeaponId.fromId(obj.optString("slot0Weapon")) ?: WeaponId.M4A1
            var slot1 = WeaponId.fromId(obj.optString("slot1Weapon")) ?: WeaponId.AWP
            if (slot0 == slot1) {
                slot1 = if (slot0 == WeaponId.AWP) WeaponId.M4A1 else WeaponId.AWP
            }
            val activeSlot = if (obj.optInt("activeLobbySlot", 0) == 1) 1 else 0
            val selWeapon = WeaponId.fromId(obj.optString("selectedWeapon"))
                ?: if (activeSlot == 0) slot0 else slot1
            val selMelee = MeleeId.fromId(obj.optString("selectedMelee")) ?: MeleeId.KNIFE
            val showcase = if (obj.optString("lobbyShowcaseMode") == "melee") "melee" else "gun"
            val selSkin = SkinId.fromId(obj.optString("selectedSkin")) ?: SkinId.MATTE_BLACK
            val selMap = MapId.fromId(obj.optString("selectedMap")) ?: MapId.NUKETOWN
            val selMode = GameMode.fromId(obj.optString("selectedMode")) ?: GameMode.TDM
            val muted = obj.optBoolean("muted", false)
            SavedLoadoutData(
                slot0Weapon = slot0,
                slot1Weapon = slot1,
                activeLobbySlot = activeSlot,
                selectedWeapon = selWeapon,
                selectedMelee = selMelee,
                lobbyShowcaseMode = showcase,
                selectedSkin = selSkin,
                selectedMap = selMap,
                selectedMode = selMode,
                muted = muted
            )
        } catch (_: Exception) {
            SavedLoadoutData()
        }
    }

    fun saveLoadoutState(data: SavedLoadoutData) {
        try {
            val obj = JSONObject()
                .put("slot0Weapon", data.slot0Weapon.id)
                .put("slot1Weapon", data.slot1Weapon.id)
                .put("activeLobbySlot", data.activeLobbySlot)
                .put("selectedWeapon", data.selectedWeapon.id)
                .put("selectedMelee", data.selectedMelee.id)
                .put("lobbyShowcaseMode", data.lobbyShowcaseMode)
                .put("selectedSkin", data.selectedSkin.id)
                .put("selectedMap", data.selectedMap.id)
                .put("selectedMode", data.selectedMode.id)
                .put("muted", data.muted)
            prefs.edit().putString(KEY_LOADOUT, obj.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun defaultSettings() = GameSettings(
        graphicsQuality = GraphicsQuality.HIGH,
        targetFps = 60,
        sensitivity = 4.8f,
        botDifficulty = BotDifficulty.NORMAL,
        autoAdsOnFire = false
    )
}
