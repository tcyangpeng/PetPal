package com.tcyangpeng.petpal.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tcyangpeng.petpal.game.Food
import com.tcyangpeng.petpal.game.GameConfig
import com.tcyangpeng.petpal.game.PetState
import com.tcyangpeng.petpal.game.Species
import com.tcyangpeng.petpal.game.Stage
import kotlinx.coroutines.delay

data class FloatText(val id: Long, val text: String, val color: Color, val slot: Int)

@Composable
fun HomeScreen(vm: PetViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val cooldowns by vm.cooldowns.collectAsStateWithLifecycle()
    val current = state ?: return
    val palette = speciesPalette(current.species)

    val floats = remember { mutableStateListOf<FloatText>() }
    var nextFloatId by remember { mutableLongStateOf(0L) }
    var nextSlot by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf<String?>(null) }
    var showFoodSheet by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showHatch by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.events.collect { ev ->
            when (ev.kind) {
                EventKind.FLOAT -> {
                    val id = nextFloatId
                    nextFloatId += 1
                    val slot = nextSlot
                    nextSlot += 1
                    floats.add(FloatText(id, ev.text, palette.accent, slot % 3))
                }
                EventKind.HATCH -> showHatch = true
                EventKind.WARN -> hint = ev.text
            }
        }
    }

    LaunchedEffect(hint) {
        if (hint != null) {
            delay(2200)
            hint = null
        }
    }

    // 宠物逝去时收起弹窗，只展示涅槃/重生覆盖层
    LaunchedEffect(current.alive) {
        if (!current.alive) {
            showFoodSheet = false
            showHatch = false
            hint = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            TopBar(current, palette, onHelp = { showHelp = true })
            Spacer(Modifier.height(10.dp))
            PetCard(
                state = current,
                palette = palette,
                floats = floats,
                onFloatDone = { id -> floats.removeAll { it.id == id } },
                onTap = { if (current.stage == Stage.EGG) vm.warmEgg() else vm.petPet() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            Spacer(Modifier.height(12.dp))
            StatsCard(current, palette)
            Spacer(Modifier.height(12.dp))
            if (current.stage == Stage.EGG) {
                BigButton(
                    text = "🔥 暖蛋",
                    sub = "孵化进度 +${GameConfig.WARM_GAIN.toInt()}%",
                    palette = palette,
                    onClick = { vm.warmEgg() },
                )
            } else {
                ActionsArea(
                    palette = palette,
                    cooldowns = cooldowns,
                    onFeed = { showFoodSheet = true },
                    onPet = { vm.petPet() },
                    onPlay = { vm.play() },
                    onBath = { vm.bath() },
                    onExplore = { vm.explore() },
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // 顶部提示条
        if (hint != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xE62D2A32))
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(hint ?: "", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!current.alive) {
            RebirthOverlay(current, palette, onRebirth = { vm.rebirth() })
        }
        if (showFoodSheet) {
            FoodSheet(
                state = current,
                palette = palette,
                onDismiss = { showFoodSheet = false },
                onFeed = { vm.feed(it) },
            )
        }
        if (showHatch) {
            HatchDialog(current, palette, onDismiss = { showHatch = false })
        }
        if (showHelp) {
            HelpDialog(
                palette = palette,
                onDismiss = { showHelp = false },
                onReset = {
                    showHelp = false
                    showResetConfirm = true
                },
            )
        }
        if (showResetConfirm) {
            ResetConfirmDialog(
                onDismiss = { showResetConfirm = false },
                onConfirm = {
                    showResetConfirm = false
                    vm.resetAll()
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 顶部栏
// ---------------------------------------------------------------------------

@Composable
private fun TopBar(state: PetState, palette: SpeciesPalette, onHelp: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF2D2A32),
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(text = "${state.stage.label} · Lv.${state.level}", bg = palette.primary, fg = Color.White)
                if (state.rebirths > 0) {
                    Pill(text = "轮回 ×${state.rebirths}", bg = palette.accent, fg = Color(0xFF3A2A00))
                }
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.92f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🪙", fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text("${state.coins}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF2D2A32))
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .clickable(onClick = onHelp),
            contentAlignment = Alignment.Center,
        ) {
            Text("?", fontSize = 16.sp, fontWeight = FontWeight.Black, color = palette.primary)
        }
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------
// 宠物舞台卡片
// ---------------------------------------------------------------------------

@Composable
private fun PetCard(
    state: PetState,
    palette: SpeciesPalette,
    floats: List<FloatText>,
    onFloatDone: (Long) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(palette.cardTop, palette.cardBottom)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.38f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.90f, size.height * 0.10f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = size.width * 0.22f,
                center = Offset(size.width * 0.06f, size.height * 0.88f),
            )
        }

        // 状态气泡
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.85f))
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(statusText(state), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.primary)
        }

        PetStageView(
            state = state,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxHeight(0.82f)
                .padding(top = 14.dp),
            onTap = onTap,
        )

        floats.forEach { f ->
            FloatingLabel(
                f = f,
                xOffset = when (f.slot) {
                    0 -> (-58).dp
                    1 -> 0.dp
                    else -> 58.dp
                },
                onDone = onFloatDone,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 26.dp),
            )
        }
    }
}

@Composable
private fun FloatingLabel(
    f: FloatText,
    xOffset: Dp,
    onDone: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val y by animateDpAsState(
        targetValue = if (started) (-66).dp else 0.dp,
        animationSpec = tween(1100, easing = FastOutSlowInEasing),
        label = "floatY",
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 0f else 1f,
        animationSpec = tween(1100, delayMillis = 300),
        label = "floatA",
    )
    LaunchedEffect(Unit) {
        delay(1200)
        onDone(f.id)
    }
    Box(
        modifier = modifier
            .offset { IntOffset(xOffset.roundToPx(), y.roundToPx()) }
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(50))
            .background(f.color)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(f.text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

private fun statusText(state: PetState): String = when {
    !state.alive -> ""
    state.stage == Stage.EGG -> "🥚 孵化进度 ${state.incubation.toInt()}%"
    state.satiety <= 0f -> "😫 饿坏了！快喂食！"
    state.satiety < 25f -> "🍽 肚子咕咕叫…"
    state.cleanliness < 25f -> "🫧 身上脏兮兮的…"
    state.mood < 25f -> "😢 有点不开心…"
    state.satiety > 70f && state.mood > 70f && state.cleanliness > 70f -> "✨ 状态超好！"
    else -> "🌱 正在健康成长中～"
}

// ---------------------------------------------------------------------------
// 属性面板
// ---------------------------------------------------------------------------

@Composable
private fun StatsCard(state: PetState, palette: SpeciesPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (state.stage == Stage.EGG) {
            StatBar("🥚", "孵化", state.incubation, palette.primary)
            Text(
                "点击「暖蛋」或轻敲蛋壳，孵化进度满 100% 就会破壳啦～",
                fontSize = 11.sp,
                color = Color(0xFF8A8395),
            )
        } else {
            StatBar("🍖", "饱食度", state.satiety, Color(0xFFFF9F43))
            StatBar("😊", "心情", state.mood, Color(0xFFFF6B9A))
            StatBar("🫧", "清洁", state.cleanliness, Color(0xFF4FB3FF))
            StatBar("❤️", "生命", state.health, if (state.health < 30f) Color(0xFFE84C4C) else Color(0xFF4CD07D))

            val next = GameConfig.expToNext(state.level)
            val expFrac by animateFloatAsState(
                targetValue = (state.exp.toFloat() / next).coerceIn(0f, 1f),
                animationSpec = tween(400),
                label = "exp",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "✨ 经验",
                    fontSize = 12.sp,
                    color = Color(0xFF6B6475),
                    modifier = Modifier.width(72.dp),
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF0ECF5))
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(expFrac)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(palette.secondary, palette.primary)))
                    )
                }
                Text(
                    "${state.exp}/$next",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3A3542),
                    modifier = Modifier
                        .width(66.dp)
                        .padding(start = 6.dp),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StatBar(emoji: String, label: String, value: Float, color: Color) {
    val frac by animateFloatAsState(
        targetValue = (value / 100f).coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "stat",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$emoji $label",
            fontSize = 12.sp,
            color = Color(0xFF6B6475),
            modifier = Modifier.width(72.dp),
            maxLines = 1,
        )
        Box(
            Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF0ECF5))
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(frac)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color)))
            )
        }
        Text(
            "${value.toInt()}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3A3542),
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.End,
        )
    }
}

// ---------------------------------------------------------------------------
// 操作区
// ---------------------------------------------------------------------------

@Composable
private fun BigButton(text: String, sub: String, palette: SpeciesPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(palette.primary, palette.accent)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(10.dp))
            Text(sub, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActionsArea(
    palette: SpeciesPalette,
    cooldowns: Map<String, Int>,
    onFeed: () -> Unit,
    onPet: () -> Unit,
    onPlay: () -> Unit,
    onBath: () -> Unit,
    onExplore: () -> Unit,
) {
    Column {
        BigButton(text = "🍖 喂食", sub = "打开食物篮", palette = palette, onClick = onFeed)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            RoundAction("✋", "抚摸", cooldowns[PetViewModel.CD_PET] ?: 0, palette, onPet)
            RoundAction("🎾", "玩耍", cooldowns[PetViewModel.CD_PLAY] ?: 0, palette, onPlay)
            RoundAction("🛁", "洗澡", cooldowns[PetViewModel.CD_BATH] ?: 0, palette, onBath)
            RoundAction("🧭", "探索", cooldowns[PetViewModel.CD_EXPLORE] ?: 0, palette, onExplore)
        }
    }
}

@Composable
private fun RoundAction(
    emoji: String,
    label: String,
    cooldown: Int,
    palette: SpeciesPalette,
    onClick: () -> Unit,
) {
    val enabled = cooldown <= 0
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (enabled) 0.95f else 0.55f))
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (enabled) {
                Text(emoji, fontSize = 22.sp)
            } else {
                Text("${cooldown}s", fontSize = 13.sp, fontWeight = FontWeight.Black, color = palette.primary)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) Color(0xFF4A4554) else Color(0xFFA9A3B3),
        )
    }
}

// ---------------------------------------------------------------------------
// 食物篮
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodSheet(
    state: PetState,
    palette: SpeciesPalette,
    onDismiss: () -> Unit,
    onFeed: (Food) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("食物篮", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF2D2A32))
                Spacer(Modifier.weight(1f))
                Text("🪙 ${state.coins}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = palette.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text("喂食可以恢复饱食度，还能增加心情和经验", fontSize = 12.sp, color = Color(0xFF8A8395))
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameConfig.foods(state.species).forEach { food ->
                    FoodRow(
                        food = food,
                        coins = state.coins,
                        satiety = state.satiety,
                        palette = palette,
                        onFeed = { onFeed(food) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodRow(
    food: Food,
    coins: Int,
    satiety: Float,
    palette: SpeciesPalette,
    onFeed: () -> Unit,
) {
    val full = satiety >= 98f
    val affordable = coins >= food.cost
    val canFeed = !full && affordable
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFF8F5FB))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(palette.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(food.emoji, fontSize = 24.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(food.name, fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF2D2A32))
            Text(food.desc, fontSize = 11.sp, color = Color(0xFF8A8395), maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(
                "饱食 +${food.satiety} · 心情 +${food.mood} · 经验 +${food.exp}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🪙 ${food.cost}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF3A3542))
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (canFeed) palette.primary else Color(0xFFD8D3E0))
                    .clickable(enabled = canFeed, onClick = onFeed)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    if (full) "吃饱了" else "喂食",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 破壳弹窗
// ---------------------------------------------------------------------------

@Composable
private fun HatchDialog(state: PetState, palette: SpeciesPalette, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🎉 破壳啦！", fontSize = 26.sp, fontWeight = FontWeight.Black, color = palette.primary)
            Spacer(Modifier.height(8.dp))
            Text(
                "${state.name} 从${state.species.eggLabel}中破壳而出！",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2D2A32),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "它成为了一只${state.stage.label}的${state.species.label}宝宝。\n从今天起，记得按时喂它吃饭哦～",
                fontSize = 13.sp,
                color = Color(0xFF6B6475),
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(palette.primary, palette.accent)))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text("开始养育", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 涅槃 / 重生 覆盖层
// ---------------------------------------------------------------------------

@Composable
private fun RebirthOverlay(state: PetState, palette: SpeciesPalette, onRebirth: () -> Unit) {
    val species = state.species
    val transition = rememberInfiniteTransition(label = "rebirth")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "ember",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.darkTop, palette.darkBottom)))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        // 上升的余烬粒子
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 28) {
                val seed = i * 0.37f
                val phase = (t + seed) % 1f
                val x = ((i * 73) % 100) / 100f * size.width
                val y = size.height * (1.05f - phase * 1.1f)
                val r = 2f + (i % 4) * 1.6f
                val alpha = (1f - phase) * 0.7f
                drawCircle(
                    color = Color(0xFFFFC24A).copy(alpha = alpha),
                    radius = r,
                    center = Offset(x, y),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Text(species.emoji, fontSize = 64.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                species.rebirthTitle,
                fontSize = 46.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFFD45C),
                letterSpacing = 8.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "${state.name} 耗尽了最后一丝力气……",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                rebirthDescription(species),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(20.dp))
            val nextRebirths = state.rebirths + 1
            val bonusNow = GameConfig.baseStats(nextRebirths).toInt()
            val expPct = ((GameConfig.expMultiplier(nextRebirths) - 1f) * 100).toInt()
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "轮回次数 ×$nextRebirths",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFD45C),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "初始属性 $bonusNow · 经验加成 +$expPct%",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFF6A623), Color(0xFFE8603C))))
                    .clickable(onClick = onRebirth),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    species.rebirthButton,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                )
            }
        }
    }
}

private fun rebirthDescription(species: Species): String = when (species) {
    Species.DRAGON -> "龙魂不灭，烈焰淬体。它的灵魂将重聚为一枚新的龙蛋，带着前世的力量等待再次破壳。"
    Species.PHOENIX -> "凤凰浴火，涅槃重生。灰烬之中，它将化作一枚新的凤蛋，带着前世的力量等待再次破壳。"
}

// ---------------------------------------------------------------------------
// 帮助 & 重置
// ---------------------------------------------------------------------------

@Composable
private fun HelpDialog(palette: SpeciesPalette, onDismiss: () -> Unit, onReset: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White)
                .padding(22.dp),
        ) {
            Text("玩法说明", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF2D2A32))
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HelpItem("🥚", "孵化", "蛋阶段点击「暖蛋」或轻敲蛋壳，孵化进度满 100% 就会破壳。")
                HelpItem("🍖", "喂食", "饱食度会随时间下降，记得按时喂食。饱食度归零后生命会不断流失，最终饿死。")
                HelpItem("🫧", "照料", "抚摸、玩耍、洗澡可以提升心情和清洁；心情或清洁过低也会慢慢损耗生命。")
                HelpItem("✨", "成长", "照顾宠物可以获得经验升级：幼年期(1级) → 少年期(4级) → 成年期(8级) → 传说期(12级)。")
                HelpItem("🔥", "轮回", "生命归零时宠物会逝去——凤凰「涅槃」、龙「重生」，化作新的蛋重新开始。每次轮回初始属性 +5（最多 +20），经验获取 +10%（最多 +50%）。")
                HelpItem("🧭", "探索", "探索可以赚取金币，用来购买食物。")
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "放生并重新选择",
                    fontSize = 12.sp,
                    color = Color(0xFFA9A3B3),
                    modifier = Modifier
                        .clickable(onClick = onReset)
                        .padding(6.dp),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.primary)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    Text("知道了", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun HelpItem(emoji: String, title: String, body: String) {
    Row {
        Text(emoji, fontSize = 15.sp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF2D2A32))
            Text(body, fontSize = 12.sp, color = Color(0xFF6B6475), lineHeight = 18.sp)
        }
    }
}

@Composable
private fun ResetConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = { Text("放生当前宠物？", fontWeight = FontWeight.Black, color = Color(0xFF2D2A32)) },
        text = { Text("这将清空当前宠物、金币和轮回进度，重新选择一颗蛋开始。", fontSize = 14.sp, color = Color(0xFF6B6475), lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("确定放生", color = Color(0xFFE84C4C), fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("再想想", color = Color(0xFF6B6475), fontWeight = FontWeight.Bold)
            }
        },
    )
}
