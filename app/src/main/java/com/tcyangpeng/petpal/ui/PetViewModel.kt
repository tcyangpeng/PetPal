package com.tcyangpeng.petpal.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tcyangpeng.petpal.game.ActionResult
import com.tcyangpeng.petpal.game.Food
import com.tcyangpeng.petpal.game.GameConfig
import com.tcyangpeng.petpal.game.GameEngine
import com.tcyangpeng.petpal.game.PetRepository
import com.tcyangpeng.petpal.game.PetState
import com.tcyangpeng.petpal.game.Species
import com.tcyangpeng.petpal.game.Stage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class EventKind { FLOAT, WARN, HATCH, BURST }

data class UiEvent(val text: String, val kind: EventKind)

class PetViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PetRepository(app)

    private val _state = MutableStateFlow<PetState?>(null)
    val state: StateFlow<PetState?> = _state.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    /** 每次成功互动 / 破壳 / 轮回时递增，用于触发宠物弹跳反馈 */
    private val _reaction = MutableStateFlow(0)
    val reaction: StateFlow<Int> = _reaction.asStateFlow()

    /** 各动作剩余冷却秒数（仅存在于内存，用于按钮禁用与倒计时显示） */
    private val _cooldowns = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cooldowns: StateFlow<Map<String, Int>> = _cooldowns.asStateFlow()

    private val lastUsed = mutableMapOf<String, Long>()
    private var tickCount = 0

    init {
        // 启动时立即补算离线期间的变化并落盘
        val loaded = repo.load()
        if (loaded != null) {
            val ticked = GameEngine.tick(loaded, System.currentTimeMillis())
            _state.value = ticked
            if (ticked != loaded) repo.save(ticked)
        }
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                tick()
            }
        }
    }

    /** 每秒推进一次，同时也用于从后台回到前台时的补算 */
    fun tick() {
        val now = System.currentTimeMillis()
        val cur = _state.value
        if (cur != null) {
            val next = GameEngine.tick(cur, now)
            if (next != cur) {
                val hatched = cur.stage == Stage.EGG && next.stage != Stage.EGG
                _state.value = next
                if (hatched) {
                    _reaction.value = _reaction.value + 1
                    _events.tryEmit(UiEvent("", EventKind.HATCH))
                }
                tickCount++
                if (tickCount % 5 == 0 || !next.alive) repo.save(next)
            }
        }
        updateCooldowns(now)
    }

    fun startGame(species: Species, name: String) {
        val s = GameEngine.newGame(species, name, System.currentTimeMillis())
        _state.value = s
        repo.save(s)
    }

    fun warmEgg() {
        val now = System.currentTimeMillis()
        val cur = _state.value ?: return
        if (cur.stage != Stage.EGG || !cur.alive) return
        if (onCooldown(CD_WARM, now)) return
        lastUsed[CD_WARM] = now
        val next = GameEngine.warmEgg(cur, now)
        _state.value = next
        repo.save(next)
        _reaction.value = _reaction.value + 1
        if (cur.stage == Stage.EGG && next.stage != Stage.EGG) {
            _events.tryEmit(UiEvent("", EventKind.HATCH))
        } else {
            _events.tryEmit(UiEvent("🔥", EventKind.BURST))
            _events.tryEmit(UiEvent("🔥 孵化 +${GameConfig.WARM_GAIN.toInt()}%", EventKind.FLOAT))
        }
        updateCooldowns(now)
    }

    fun feed(food: Food) {
        val cur = _state.value ?: return
        handleResult(GameEngine.feed(cur, food, System.currentTimeMillis()), ACTION_FEED)
    }

    fun play() = runAction(CD_PLAY) { s, now -> GameEngine.play(s, now) }

    fun bath() = runAction(CD_BATH) { s, now -> GameEngine.bath(s, now) }

    fun petPet() = runAction(CD_PET) { s, now -> GameEngine.pet(s, now) }

    fun explore() = runAction(CD_EXPLORE) { s, now -> GameEngine.explore(s, now) }

    private fun runAction(key: String, block: (PetState, Long) -> ActionResult) {
        val now = System.currentTimeMillis()
        val cur = _state.value ?: return
        if (onCooldown(key, now)) return
        handleResult(block(cur, now), key)
    }

    /** 死亡后点击「涅槃 / 重生」：化作新的蛋重新开始 */
    fun rebirth() {
        val cur = _state.value ?: return
        if (cur.alive) return
        val next = GameEngine.rebirth(cur, System.currentTimeMillis())
        _state.value = next
        repo.save(next)
        _reaction.value = _reaction.value + 1
        _events.tryEmit(UiEvent("✨", EventKind.BURST))
        _events.tryEmit(UiEvent("✨ 轮回 ×${next.rebirths}", EventKind.FLOAT))
    }

    /** 放生并重新选择蛋 */
    fun resetAll() {
        repo.clear()
        lastUsed.clear()
        _cooldowns.value = emptyMap()
        _state.value = null
    }

    private fun handleResult(res: ActionResult, actionKey: String?) {
        if (!res.ok) {
            if (res.state != _state.value) _state.value = res.state
            _events.tryEmit(UiEvent(res.message, EventKind.WARN))
            return
        }
        val now = System.currentTimeMillis()
        if (actionKey != null) lastUsed[actionKey] = now
        _state.value = res.state
        repo.save(res.state)
        _reaction.value = _reaction.value + 1
        emitBurst(actionKey)
        emitFloats(res)
        if (res.leveledUp) {
            if (res.newStage != null) {
                _events.tryEmit(UiEvent("🎉 进化为${res.newStage.label}！", EventKind.FLOAT))
            } else {
                _events.tryEmit(UiEvent("🎉 升级！Lv.${res.state.level}", EventKind.FLOAT))
            }
        }
        updateCooldowns(now)
    }

    /** 动作对应的粒子特效表情 */
    private fun emitBurst(actionKey: String?) {
        val emojis: List<String> = when (actionKey) {
            ACTION_FEED -> listOf("🍖", "❤️", "✨")
            CD_PLAY -> listOf("🎾", "😄", "✨")
            CD_BATH -> listOf("🫧", "💧", "✨")
            CD_PET -> listOf("❤️", "💕")
            CD_EXPLORE -> listOf("🪙", "🧭", "✨")
            else -> emptyList()
        }
        for (e in emojis) _events.tryEmit(UiEvent(e, EventKind.BURST))
    }

    private fun emitFloats(res: ActionResult) {
        if (res.satietyGained > 0.5f) {
            _events.tryEmit(UiEvent("🍖 饱食 +${res.satietyGained.toInt()}", EventKind.FLOAT))
        }
        if (res.moodGained > 0.5f) {
            _events.tryEmit(UiEvent("😊 心情 +${res.moodGained.toInt()}", EventKind.FLOAT))
        }
        if (res.cleanGained > 0.5f) {
            _events.tryEmit(UiEvent("🫧 清洁 +${res.cleanGained.toInt()}", EventKind.FLOAT))
        }
        if (res.coinsGained > 0) {
            _events.tryEmit(UiEvent("🪙 金币 +${res.coinsGained}", EventKind.FLOAT))
        }
        if (res.expGained > 0) {
            _events.tryEmit(UiEvent("✨ 经验 +${res.expGained}", EventKind.FLOAT))
        }
    }

    private fun onCooldown(key: String, now: Long): Boolean =
        (lastUsed[key] ?: 0L) + (COOLDOWN_MS[key] ?: 0L) > now

    private fun updateCooldowns(now: Long) {
        val m = mutableMapOf<String, Int>()
        for ((k, used) in lastUsed) {
            val left = used + (COOLDOWN_MS[k] ?: 0L) - now
            if (left > 0) m[k] = ((left + 999) / 1000).toInt()
        }
        if (m != _cooldowns.value) _cooldowns.value = m
    }

    companion object {
        const val ACTION_FEED = "feed"
        const val CD_PET = "pet"
        const val CD_PLAY = "play"
        const val CD_BATH = "bath"
        const val CD_EXPLORE = "explore"
        const val CD_WARM = "warm"

        private val COOLDOWN_MS = mapOf(
            CD_PET to 1000L,
            CD_PLAY to 4000L,
            CD_BATH to 6000L,
            CD_EXPLORE to 40000L,
            CD_WARM to 300L,
        )
    }
}
