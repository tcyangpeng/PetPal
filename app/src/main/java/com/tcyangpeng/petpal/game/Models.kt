package com.tcyangpeng.petpal.game

/** 宠物种族 */
enum class Species(
    val label: String,
    val eggLabel: String,
    val defaultName: String,
    val rebirthTitle: String,
    val rebirthButton: String,
    val emoji: String,
    val tagline: String,
) {
    DRAGON("龙", "龙蛋", "小龙", "重生", "重聚龙蛋", "🐉", "坚毅沉稳 · 死后重生"),
    PHOENIX("凤凰", "凤蛋", "小凤", "涅槃", "浴火重生", "🔥", "热情灵动 · 涅槃不死");

    companion object {
        fun fromName(name: String): Species = entries.firstOrNull { it.name == name } ?: DRAGON
    }
}

/** 成长阶段 */
enum class Stage(val label: String, val minLevel: Int) {
    EGG("蛋", 0),
    BABY("幼年期", 1),
    TEEN("少年期", 4),
    ADULT("成年期", 8),
    LEGEND("传说期", 12),
}

/** 食物 */
data class Food(
    val id: String,
    val name: String,
    val emoji: String,
    val desc: String,
    val satiety: Int,
    val mood: Int,
    val exp: Int,
    val cost: Int,
)

/** 宠物完整状态（可序列化到本地） */
data class PetState(
    val species: Species,
    val name: String,
    val stage: Stage = Stage.EGG,
    val level: Int = 1,
    val exp: Int = 0,
    val satiety: Float = 80f,
    val mood: Float = 80f,
    val cleanliness: Float = 80f,
    val health: Float = 100f,
    val incubation: Float = 0f,
    val coins: Int = 60,
    val rebirths: Int = 0,
    val alive: Boolean = true,
    val lastTickAt: Long = 0L,
    val createdAt: Long = 0L,
    val totalFeeds: Int = 0,
    val totalDeaths: Int = 0,
    // 成长档案：跨轮回保留
    val maxLevel: Int = 1,
    val maxStage: Stage = Stage.EGG,
)

/** 游戏数值配置 */
object GameConfig {
    const val MAX_STAT = 100f

    // 每秒衰减速率（以秒为单位，方便离线时间补算）
    const val SATIETY_DECAY = 1f / 36f          // 饱食度约 60 分钟掉完
    const val MOOD_DECAY = 1f / 75f             // 心情约 125 分钟掉完
    const val CLEAN_DECAY = 1f / 90f            // 清洁约 150 分钟掉完

    // 生命变化
    const val STARVE_HEALTH_DECAY = 1f / 14f    // 饿肚子时生命约 23 分钟掉完
    const val NEGLECT_HEALTH_DECAY = 1f / 70f   // 心情/清洁过低时缓慢掉血
    const val HEALTH_REGEN = 1f / 25f           // 状态良好时缓慢回血

    // 蛋阶段
    const val INCUBATION_PASSIVE = 1f / 8f      // 自然孵化：每秒 +1/8，约 13 分钟
    const val WARM_GAIN = 4f                    // 每次暖蛋 +4%

    // 初始资源
    const val START_COINS = 60
    const val BASE_STAT = 80f

    // 轮回奖励
    const val REBIRTH_STAT_BONUS = 5f           // 每次轮回初始属性 +5
    const val REBIRTH_STAT_BONUS_MAX_REBIRTHS = 4   // 最多 +20
    const val REBIRTH_EXP_BONUS = 0.10f         // 每次轮回经验 +10%
    const val REBIRTH_EXP_BONUS_MAX_REBIRTHS = 5    // 最多 +50%

    const val MAX_OFFLINE_SECONDS = 7 * 24 * 3600f

    fun foods(species: Species): List<Food> = when (species) {
        Species.DRAGON -> listOf(
            Food("meat", "烤灵肉", "🍖", "香喷喷的烤肉，小龙的最爱", 22, 3, 8, 4),
            Food("crystal", "龙晶果", "🍎", "蕴含龙气的果实，营养丰富", 45, 6, 16, 10),
            Food("feast", "炎龙大餐", "🍗", "豪华大餐，饱腹感十足", 80, 10, 28, 20),
        )
        Species.PHOENIX -> listOf(
            Food("berry", "灵果", "🍑", "清甜的灵果，小凤很喜欢", 22, 3, 8, 4),
            Food("nectar", "凤焰花蜜", "🍯", "带着火焰气息的花蜜", 45, 6, 16, 10),
            Food("godfruit", "涅槃神果", "🍎", "传说中的神果，能量满满", 80, 10, 28, 20),
        )
    }

    /** 升到下一级所需经验 */
    fun expToNext(level: Int): Int = 20 + 10 * level

    /** 等级对应的成长阶段 */
    fun stageForLevel(level: Int): Stage = when {
        level >= Stage.LEGEND.minLevel -> Stage.LEGEND
        level >= Stage.ADULT.minLevel -> Stage.ADULT
        level >= Stage.TEEN.minLevel -> Stage.TEEN
        else -> Stage.BABY
    }

    /** 轮回后的初始属性（基础 80，每次 +5，最多 +20） */
    fun baseStats(rebirths: Int): Float =
        minOf(MAX_STAT, BASE_STAT + REBIRTH_STAT_BONUS * minOf(rebirths, REBIRTH_STAT_BONUS_MAX_REBIRTHS))

    /** 经验倍率（每次轮回 +10%，最多 +50%） */
    fun expMultiplier(rebirths: Int): Float =
        1f + REBIRTH_EXP_BONUS * minOf(rebirths, REBIRTH_EXP_BONUS_MAX_REBIRTHS)
}

/** 一次动作的结果 */
data class ActionResult(
    val state: PetState,
    val ok: Boolean,
    val message: String,
    val expGained: Int = 0,
    val leveledUp: Boolean = false,
    val newStage: Stage? = null,
    val coinsGained: Int = 0,
    val satietyGained: Float = 0f,
    val moodGained: Float = 0f,
    val cleanGained: Float = 0f,
)
