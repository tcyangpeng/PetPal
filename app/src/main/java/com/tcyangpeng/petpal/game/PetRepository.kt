package com.tcyangpeng.petpal.game

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

/** 使用 SharedPreferences + JSON 持久化宠物状态 */
class PetRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("petpal", Context.MODE_PRIVATE)

    fun load(): PetState? {
        val raw = prefs.getString(KEY_PET, null) ?: return null
        return runCatching { parse(JSONObject(raw)) }.getOrNull()
    }

    fun save(state: PetState) {
        prefs.edit { putString(KEY_PET, toJson(state).toString()) }
    }

    fun clear() {
        prefs.edit { remove(KEY_PET) }
    }

    private fun toJson(s: PetState): JSONObject = JSONObject().apply {
        put("species", s.species.name)
        put("name", s.name)
        put("stage", s.stage.name)
        put("level", s.level)
        put("exp", s.exp)
        put("satiety", s.satiety.toDouble())
        put("mood", s.mood.toDouble())
        put("cleanliness", s.cleanliness.toDouble())
        put("health", s.health.toDouble())
        put("incubation", s.incubation.toDouble())
        put("coins", s.coins)
        put("rebirths", s.rebirths)
        put("alive", s.alive)
        put("lastTickAt", s.lastTickAt)
        put("createdAt", s.createdAt)
        put("totalFeeds", s.totalFeeds)
        put("totalDeaths", s.totalDeaths)
        put("maxLevel", s.maxLevel)
        put("maxStage", s.maxStage.name)
    }

    private fun parse(o: JSONObject): PetState {
        val stage = runCatching { Stage.valueOf(o.optString("stage", Stage.EGG.name)) }.getOrDefault(Stage.EGG)
        val level = o.optInt("level", 1).coerceAtLeast(1)
        return PetState(
            species = Species.fromName(o.optString("species", Species.DRAGON.name)),
            name = o.optString("name", "小龙"),
            stage = stage,
            level = level,
            exp = o.optInt("exp", 0).coerceAtLeast(0),
            satiety = o.optDouble("satiety", 80.0).toFloat(),
            mood = o.optDouble("mood", 80.0).toFloat(),
            cleanliness = o.optDouble("cleanliness", 80.0).toFloat(),
            health = o.optDouble("health", 100.0).toFloat(),
            incubation = o.optDouble("incubation", 0.0).toFloat(),
            coins = o.optInt("coins", 60),
            rebirths = o.optInt("rebirths", 0),
            alive = o.optBoolean("alive", true),
            lastTickAt = o.optLong("lastTickAt", System.currentTimeMillis()),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            totalFeeds = o.optInt("totalFeeds", 0),
            totalDeaths = o.optInt("totalDeaths", 0),
            maxLevel = o.optInt("maxLevel", level).coerceAtLeast(1),
            maxStage = runCatching { Stage.valueOf(o.optString("maxStage", stage.name)) }.getOrDefault(stage),
        )
    }

    companion object {
        private const val KEY_PET = "pet"
    }
}
