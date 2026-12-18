package com.tcyangpeng.petpal.game

import kotlin.math.ceil
import kotlin.random.Random

/**
 * 游戏核心引擎：纯函数，无 Android 依赖，方便单元测试。
 *
 * 时间推进采用「按真实时间补算」：每次 tick 根据距离上次 tick 的秒数模拟衰减，
 * 因此 App 退到后台或被杀掉后，再次打开会自动补算离线期间的变化（包括饿死）。
 */
object GameEngine {

    fun newGame(species: Species, name: String, now: Long): PetState {
        val base = GameConfig.baseStats(0)
        return PetState(
            species = species,
            name = name.trim().ifBlank { species.defaultName },
            stage = Stage.EGG,
            level = 1,
            exp = 0,
            satiety = base,
            mood = base,
            cleanliness = base,
            health = 100f,
            incubation = 0f,
            coins = GameConfig.START_COINS,
            rebirths = 0,
            alive = true,
            lastTickAt = now,
            createdAt = now,
        )
    }

    /** 按真实时间推进游戏状态。 */
    fun tick(state: PetState, now: Long): PetState {
        if (!state.alive) return state
        val elapsed = ((now - state.lastTickAt) / 1000f).coerceIn(0f, GameConfig.MAX_OFFLINE_SECONDS)
        if (elapsed <= 0f) return state.copy(lastTickAt = now)

        if (state.stage == Stage.EGG) {
            val inc = (state.incubation + GameConfig.INCUBATION_PASSIVE * elapsed)
                .coerceAtMost(GameConfig.MAX_STAT)
            val next = state.copy(incubation = inc, lastTickAt = now)
            return if (inc >= GameConfig.MAX_STAT) hatch(next) else next
        }

        var satiety = state.satiety
        var mood = state.mood
        var clean = state.cleanliness
        var health = state.health
        var dead = false

        val steps = ceil(elapsed / 5f).toInt().coerceIn(1, 5000)
        val dt = elapsed / steps
        for (i in 0 until steps) {
            satiety = (satiety - GameConfig.SATIETY_DECAY * dt).coerceAtLeast(0f)
            mood = (mood - GameConfig.MOOD_DECAY * dt).coerceAtLeast(0f)
            clean = (clean - GameConfig.CLEAN_DECAY * dt).coerceAtLeast(0f)

            when {
                satiety <= 0f -> health -= GameConfig.STARVE_HEALTH_DECAY * dt
                mood < 15f || clean < 15f -> health -= GameConfig.NEGLECT_HEALTH_DECAY * dt
                satiety > 50f && mood > 40f && clean > 40f ->
                    health = (health + GameConfig.HEALTH_REGEN * dt).coerceAtMost(GameConfig.MAX_STAT)
            }
            if (health <= 0f) {
                health = 0f
                dead = true
                break
            }
        }

        val next = state.copy(
            satiety = satiety,
            mood = mood,
            cleanliness = clean,
            health = health,
            lastTickAt = now,
        )
        return if (dead) {
            next.copy(alive = false, totalDeaths = state.totalDeaths + 1)
        } else {
            next
        }
    }

    /** 暖蛋：增加孵化进度，满 100% 破壳。 */
    fun warmEgg(state: PetState, now: Long): PetState {
        if (!state.alive || state.stage != Stage.EGG) return state
        val inc = (state.incubation + GameConfig.WARM_GAIN).coerceAtMost(GameConfig.MAX_STAT)
        val next = state.copy(incubation = inc, lastTickAt = now)
        return if (inc >= GameConfig.MAX_STAT) hatch(next) else next
    }

    /** 破壳：从蛋变为幼年期。 */
    fun hatch(state: PetState): PetState {
        if (state.stage != Stage.EGG) return state
        return state.copy(
            stage = Stage.BABY,
            level = maxOf(state.level, 1),
            exp = 0,
            incubation = GameConfig.MAX_STAT,
            health = GameConfig.MAX_STAT,
            alive = true,
            maxLevel = maxOf(state.maxLevel, 1),
            maxStage = if (state.maxStage.ordinal < Stage.BABY.ordinal) Stage.BABY else state.maxStage,
        )
    }

    /** 喂食 */
    fun feed(state: PetState, food: Food, now: Long): ActionResult {
        val s = tick(state, now)
        if (!s.alive) return ActionResult(s, false, "它已经离开了……")
        if (s.stage == Stage.EGG) return ActionResult(s, false, "蛋还没孵化呢～")
        if (s.satiety >= 98f) return ActionResult(s, false, "已经吃得饱饱的啦～")
        if (s.coins < food.cost) return ActionResult(s, false, "金币不够啦，去探索赚点金币吧！")

        val beforeStage = s.stage
        val satBefore = s.satiety
        val moodBefore = s.mood
        val s1 = s.copy(
            satiety = (s.satiety + food.satiety).coerceAtMost(GameConfig.MAX_STAT),
            mood = (s.mood + food.mood).coerceAtMost(GameConfig.MAX_STAT),
            coins = s.coins - food.cost,
            totalFeeds = s.totalFeeds + 1,
        )
        val (s2, gained, leveled) = grantExp(s1, food.exp)
        return ActionResult(
            state = s2,
            ok = true,
            message = "${food.emoji} ${food.name} 下肚啦！",
            expGained = gained,
            leveledUp = leveled,
            newStage = if (s2.stage != beforeStage) s2.stage else null,
            satietyGained = s2.satiety - satBefore,
            moodGained = s2.mood - moodBefore,
        )
    }

    /** 玩耍：提升心情、消耗一点饱食和清洁，获得少量金币与经验 */
    fun play(state: PetState, now: Long): ActionResult {
        val s = tick(state, now)
        if (!s.alive) return ActionResult(s, false, "它已经离开了……")
        if (s.stage == Stage.EGG) return ActionResult(s, false, "蛋宝宝还在睡觉呢～")

        val beforeStage = s.stage
        val satBefore = s.satiety
        val moodBefore = s.mood
        val cleanBefore = s.cleanliness
        val s1 = s.copy(
            mood = (s.mood + 16f).coerceAtMost(GameConfig.MAX_STAT),
            satiety = (s.satiety - 5f).coerceAtLeast(0f),
            cleanliness = (s.cleanliness - 5f).coerceAtLeast(0f),
            coins = s.coins + 2,
        )
        val (s2, gained, leveled) = grantExp(s1, 15)
        return ActionResult(
            state = s2,
            ok = true,
            message = "玩球玩得超开心！",
            expGained = gained,
            leveledUp = leveled,
            newStage = if (s2.stage != beforeStage) s2.stage else null,
            coinsGained = 2,
            satietyGained = s2.satiety - satBefore,
            moodGained = s2.mood - moodBefore,
            cleanGained = s2.cleanliness - cleanBefore,
        )
    }

    /** 洗澡 */
    fun bath(state: PetState, now: Long): ActionResult {
        val s = tick(state, now)
        if (!s.alive) return ActionResult(s, false, "它已经离开了……")
        if (s.stage == Stage.EGG) return ActionResult(s, false, "蛋宝宝还在睡觉呢～")

        val beforeStage = s.stage
        val moodBefore = s.mood
        val cleanBefore = s.cleanliness
        val s1 = s.copy(
            cleanliness = (s.cleanliness + 35f).coerceAtMost(GameConfig.MAX_STAT),
            mood = (s.mood + 6f).coerceAtMost(GameConfig.MAX_STAT),
        )
        val (s2, gained, leveled) = grantExp(s1, 10)
        return ActionResult(
            state = s2,
            ok = true,
            message = "洗得香喷喷～",
            expGained = gained,
            leveledUp = leveled,
            newStage = if (s2.stage != beforeStage) s2.stage else null,
            moodGained = s2.mood - moodBefore,
            cleanGained = s2.cleanliness - cleanBefore,
        )
    }

    /** 抚摸 */
    fun pet(state: PetState, now: Long): ActionResult {
        val s = tick(state, now)
        if (!s.alive) return ActionResult(s, false, "它已经离开了……")
        if (s.stage == Stage.EGG) return ActionResult(s, false, "蛋宝宝还在睡觉呢～")

        val beforeStage = s.stage
        val moodBefore = s.mood
        val s1 = s.copy(mood = (s.mood + 7f).coerceAtMost(GameConfig.MAX_STAT))
        val (s2, gained, leveled) = grantExp(s1, 3)
        return ActionResult(
            state = s2,
            ok = true,
            message = "蹭蹭你的手～",
            expGained = gained,
            leveledUp = leveled,
            newStage = if (s2.stage != beforeStage) s2.stage else null,
            moodGained = s2.mood - moodBefore,
        )
    }

    /** 探索：赚取金币 */
    fun explore(state: PetState, now: Long): ActionResult {
        val s = tick(state, now)
        if (!s.alive) return ActionResult(s, false, "它已经离开了……")
        if (s.stage == Stage.EGG) return ActionResult(s, false, "蛋宝宝还在睡觉呢～")

        val beforeStage = s.stage
        val found = Random.nextInt(8, 17)
        val s1 = s.copy(coins = s.coins + found)
        val (s2, gained, leveled) = grantExp(s1, 8)
        return ActionResult(
            state = s2,
            ok = true,
            message = "探索归来，带回 $found 金币！",
            expGained = gained,
            leveledUp = leveled,
            newStage = if (s2.stage != beforeStage) s2.stage else null,
            coinsGained = found,
        )
    }

    /**
     * 轮回：宠物死亡后化作新的蛋。
     * 凤凰 → 涅槃，龙 → 重生；保留种族、名字、金币，轮回次数 +1 并获得永久加成。
     */
    fun rebirth(state: PetState, now: Long): PetState {
        if (state.alive) return state
        val r = state.rebirths + 1
        val base = GameConfig.baseStats(r)
        return state.copy(
            stage = Stage.EGG,
            level = 1,
            exp = 0,
            incubation = 0f,
            alive = true,
            health = GameConfig.MAX_STAT,
            satiety = base,
            mood = base,
            cleanliness = base,
            rebirths = r,
            lastTickAt = now,
        )
    }

    /** 发放经验并处理升级/阶段变化。返回 (新状态, 实际获得的经验, 是否升级)。 */
    private fun grantExp(state: PetState, rawExp: Int): Triple<PetState, Int, Boolean> {
        val gained = (rawExp * GameConfig.expMultiplier(state.rebirths)).toInt().coerceAtLeast(1)
        var exp = state.exp + gained
        var level = state.level
        var leveled = false
        while (exp >= GameConfig.expToNext(level)) {
            exp -= GameConfig.expToNext(level)
            level++
            leveled = true
        }
        val newStage = GameConfig.stageForLevel(level)
        val bestStage = if (newStage.ordinal > state.maxStage.ordinal) newStage else state.maxStage
        return Triple(
            state.copy(
                exp = exp,
                level = level,
                stage = newStage,
                maxLevel = maxOf(state.maxLevel, level),
                maxStage = bestStage,
            ),
            gained,
            leveled,
        )
    }
}
