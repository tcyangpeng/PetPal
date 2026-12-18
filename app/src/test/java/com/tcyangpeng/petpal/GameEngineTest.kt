package com.tcyangpeng.petpal

import com.tcyangpeng.petpal.game.GameConfig
import com.tcyangpeng.petpal.game.GameEngine
import com.tcyangpeng.petpal.game.PetState
import com.tcyangpeng.petpal.game.Species
import com.tcyangpeng.petpal.game.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private val now = 1_000_000L

    private fun adultState(
        species: Species = Species.DRAGON,
        level: Int = 1,
        exp: Int = 0,
        satiety: Float = 80f,
        mood: Float = 80f,
        cleanliness: Float = 80f,
        health: Float = 100f,
        coins: Int = 100,
        rebirths: Int = 0,
        alive: Boolean = true,
    ) = PetState(
        species = species,
        name = "测试",
        stage = GameConfig.stageForLevel(level),
        level = level,
        exp = exp,
        satiety = satiety,
        mood = mood,
        cleanliness = cleanliness,
        health = health,
        incubation = 100f,
        coins = coins,
        rebirths = rebirths,
        alive = alive,
        lastTickAt = now,
        createdAt = now,
    )

    @Test
    fun newGame_startsAsEggWithCoins() {
        val s = GameEngine.newGame(Species.DRAGON, "", now)
        assertEquals(Stage.EGG, s.stage)
        assertEquals("小龙", s.name)
        assertEquals(GameConfig.START_COINS, s.coins)
        assertTrue(s.alive)
        assertEquals(0f, s.incubation, 0.001f)
    }

    @Test
    fun warmEgg_25TapsHatches() {
        var s = GameEngine.newGame(Species.PHOENIX, "小凤", now)
        repeat(25) { s = GameEngine.warmEgg(s, now) }
        assertEquals(Stage.BABY, s.stage)
        assertEquals(1, s.level)
        assertTrue(s.alive)
        assertEquals(100f, s.incubation, 0.001f)
    }

    @Test
    fun egg_hatchesPassivelyOverTime() {
        val s = GameEngine.newGame(Species.DRAGON, "小龙", now)
        // 每秒 +1/8，约 800 秒自然孵化
        val mid = GameEngine.tick(s, now + 400_000L)
        assertEquals(Stage.EGG, mid.stage)
        assertEquals(50f, mid.incubation, 0.5f)

        val done = GameEngine.tick(mid, now + 800_000L)
        assertEquals(Stage.BABY, done.stage)
    }

    @Test
    fun tick_decaysSatietyOverTime() {
        val s = adultState(satiety = 100f, mood = 100f, cleanliness = 100f)
        val after = GameEngine.tick(s, now + 360_000L) // 6 分钟
        assertEquals(90f, after.satiety, 0.3f)
        assertEquals(95.2f, after.mood, 0.3f)
        assertEquals(96f, after.cleanliness, 0.3f)
    }

    @Test
    fun starvation_killsPet() {
        // 饱食度为 0，生命每秒流失 1/14，约 1400 秒后死亡
        val s = adultState(satiety = 0f, health = 100f)
        val mid = GameEngine.tick(s, now + 700_000L)
        assertTrue(mid.alive)
        assertEquals(50f, mid.health, 1f)

        val dead = GameEngine.tick(s, now + 1_500_000L)
        assertFalse(dead.alive)
        assertEquals(0f, dead.health, 0.001f)
        assertEquals(1, dead.totalDeaths)
    }

    @Test
    fun deadPet_staysDeadOnFurtherTicks() {
        val dead = adultState(satiety = 0f, health = 0f, alive = false)
        val after = GameEngine.tick(dead, now + 10_000_000L)
        assertFalse(after.alive)
        assertEquals(dead, after)
    }

    @Test
    fun goodCare_regeneratesHealth() {
        val s = adultState(satiety = 100f, mood = 100f, cleanliness = 100f, health = 50f)
        val after = GameEngine.tick(s, now + 250_000L)
        assertTrue("生命应缓慢回复，实际=${after.health}", after.health > 55f)
        assertTrue(after.alive)
    }

    @Test
    fun feed_restoresSatietyAndCostsCoins() {
        val s = adultState(satiety = 40f, mood = 50f, coins = 100)
        val food = GameConfig.foods(Species.DRAGON).first() // 烤灵肉 22 饱食 / 4 金币
        val res = GameEngine.feed(s, food, now)
        assertTrue(res.ok)
        assertEquals(62f, res.state.satiety, 0.01f)
        assertEquals(53f, res.state.mood, 0.01f)
        assertEquals(96, res.state.coins)
        assertEquals(1, res.state.totalFeeds)
        assertTrue(res.expGained > 0)
    }

    @Test
    fun feed_rejectedWhenFullOrPoor() {
        val food = GameConfig.foods(Species.DRAGON).first()

        val full = GameEngine.feed(adultState(satiety = 100f), food, now)
        assertFalse(full.ok)
        assertEquals(100, full.state.coins)

        val poor = GameEngine.feed(adultState(satiety = 10f, coins = 1), food, now)
        assertFalse(poor.ok)
        assertEquals(1, poor.state.coins)

        val egg = GameEngine.feed(GameEngine.newGame(Species.DRAGON, "小龙", now), food, now)
        assertFalse(egg.ok)
    }

    @Test
    fun play_bath_pet_explore_work() {
        val s = adultState(satiety = 50f, mood = 50f, cleanliness = 50f, coins = 10)

        val played = GameEngine.play(s, now)
        assertTrue(played.ok)
        assertEquals(66f, played.state.mood, 0.01f)
        assertEquals(45f, played.state.satiety, 0.01f)
        assertEquals(12, played.state.coins)

        val bathed = GameEngine.bath(s, now)
        assertTrue(bathed.ok)
        assertEquals(85f, bathed.state.cleanliness, 0.01f)

        val petted = GameEngine.pet(s, now)
        assertTrue(petted.ok)
        assertEquals(57f, petted.state.mood, 0.01f)

        val explored = GameEngine.explore(s, now)
        assertTrue(explored.ok)
        assertTrue(explored.state.coins in 18..26)
        assertTrue(explored.coinsGained in 8..16)
    }

    @Test
    fun levelUp_changesStageAtThresholds() {
        // 3 级升 4 级需要 20 + 10*3 = 50 经验
        val near = adultState(level = 3, exp = 45)
        val food = GameConfig.foods(Species.DRAGON).first() // +8 经验
        val res = GameEngine.feed(near, food, now)
        assertTrue(res.ok)
        assertTrue(res.leveledUp)
        assertEquals(4, res.state.level)
        assertEquals(Stage.TEEN, res.state.stage)
        assertEquals(Stage.TEEN, res.newStage)
        assertEquals(3, res.state.exp) // 45 + 8 - 50
    }

    @Test
    fun stageForLevel_matchesDesign() {
        assertEquals(Stage.BABY, GameConfig.stageForLevel(1))
        assertEquals(Stage.BABY, GameConfig.stageForLevel(3))
        assertEquals(Stage.TEEN, GameConfig.stageForLevel(4))
        assertEquals(Stage.ADULT, GameConfig.stageForLevel(8))
        assertEquals(Stage.LEGEND, GameConfig.stageForLevel(12))
        assertEquals(Stage.LEGEND, GameConfig.stageForLevel(30))
    }

    @Test
    fun rebirth_phoenixNirvanaAndDragonRebirth() {
        for (species in Species.entries) {
            val dead = adultState(
                species = species,
                satiety = 0f,
                health = 0f,
                alive = false,
                rebirths = 1,
                coins = 77,
                level = 6,
            )
            val reborn = GameEngine.rebirth(dead, now + 5000L)
            assertTrue(reborn.alive)
            assertEquals(species, reborn.species)
            assertEquals("测试", reborn.name)
            assertEquals(Stage.EGG, reborn.stage)
            assertEquals(1, reborn.level)
            assertEquals(0, reborn.exp)
            assertEquals(0f, reborn.incubation, 0.001f)
            assertEquals(2, reborn.rebirths)
            assertEquals(77, reborn.coins)
            // 2 次轮回 → 初始属性 80 + 10 = 90
            assertEquals(90f, reborn.satiety, 0.01f)
            assertEquals(90f, reborn.mood, 0.01f)
            assertEquals(90f, reborn.cleanliness, 0.01f)
            assertEquals(100f, reborn.health, 0.001f)
        }

        // 凤凰叫「涅槃」，龙叫「重生」
        assertEquals("涅槃", Species.PHOENIX.rebirthTitle)
        assertEquals("重生", Species.DRAGON.rebirthTitle)
    }

    @Test
    fun rebirth_alivePetCannotRebirth() {
        val alive = adultState()
        assertEquals(alive, GameEngine.rebirth(alive, now))
    }

    @Test
    fun rebirthBonuses_areCapped() {
        assertEquals(100f, GameConfig.baseStats(4), 0.001f)
        assertEquals(100f, GameConfig.baseStats(99), 0.001f)
        assertEquals(1.5f, GameConfig.expMultiplier(5), 0.001f)
        assertEquals(1.5f, GameConfig.expMultiplier(50), 0.001f)
    }

    @Test
    fun rebirthBonus_appliesExpMultiplier() {
        val s = adultState(rebirths = 5, satiety = 10f, coins = 100) // 1.5 倍经验
        val food = GameConfig.foods(Species.DRAGON).first() // 基础 8 经验
        val res = GameEngine.feed(s, food, now)
        assertTrue(res.ok)
        assertEquals(12, res.expGained)
    }

    @Test
    fun offlineLongTime_starvesAndDies() {
        val s = adultState(satiety = 80f, health = 100f)
        // 离线 3 小时：饱食度 80 约 48 分钟后归零，随后约 23 分钟生命耗尽
        val after = GameEngine.tick(s, now + 3 * 3600_000L)
        assertFalse(after.alive)
        assertNull(GameEngine.feed(after, GameConfig.foods(Species.DRAGON).first(), now + 3 * 3600_000L).takeIf { it.ok })
    }

    @Test
    fun hatch_keepsPetInfoAndResetsHealth() {
        val egg = GameEngine.newGame(Species.PHOENIX, "小凤", now).copy(incubation = 96f)
        val hatched = GameEngine.warmEgg(egg, now)
        assertEquals(Stage.BABY, hatched.stage)
        assertEquals("小凤", hatched.name)
        assertEquals(Species.PHOENIX, hatched.species)
        assertEquals(100f, hatched.health, 0.001f)
        assertNotNull(hatched.lastTickAt)
    }

    @Test
    fun archive_tracksMaxLevelAndStage() {
        // 孵化后图鉴解锁幼年期
        val egg = GameEngine.newGame(Species.DRAGON, "小龙", now).copy(incubation = 96f)
        val hatched = GameEngine.warmEgg(egg, now)
        assertEquals(1, hatched.maxLevel)
        assertEquals(Stage.BABY, hatched.maxStage)

        // 升级到少年期（4 级）后，最高等级与最高阶段同步更新
        val near = hatched.copy(level = 3, exp = 45)
        val res = GameEngine.feed(near, GameConfig.foods(Species.DRAGON).first(), now)
        assertTrue(res.ok)
        assertEquals(4, res.state.maxLevel)
        assertEquals(Stage.TEEN, res.state.maxStage)

        // 轮回后档案保留，不随重生清零
        val dead = res.state.copy(alive = false, health = 0f, satiety = 0f)
        val reborn = GameEngine.rebirth(dead, now + 1000L)
        assertEquals(Stage.EGG, reborn.stage)
        assertEquals(1, reborn.level)
        assertEquals(4, reborn.maxLevel)
        assertEquals(Stage.TEEN, reborn.maxStage)
    }

    @Test
    fun archive_doesNotRegressAfterRebirthAndRehatch() {
        val dead = adultState(alive = false, health = 0f, satiety = 0f, level = 9, rebirths = 1)
            .copy(maxLevel = 9, maxStage = Stage.ADULT)
        val reborn = GameEngine.rebirth(dead, now + 1000L)
        // 轮回后档案保留
        assertEquals(Stage.ADULT, reborn.maxStage)
        assertEquals(9, reborn.maxLevel)
        val egg = reborn.copy(incubation = 96f)
        val hatched = GameEngine.warmEgg(egg, now + 2000L)
        // 重新孵化不应把最高阶段回退成幼年期
        assertEquals(Stage.ADULT, hatched.maxStage)
        assertEquals(9, hatched.maxLevel)
    }
}
