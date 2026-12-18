package com.tcyangpeng.petpal.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import com.tcyangpeng.petpal.game.PetState
import com.tcyangpeng.petpal.game.Species
import com.tcyangpeng.petpal.game.Stage
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 宠物舞台：根据状态绘制蛋 / 龙 / 凤凰，并带有呼吸、扇翅、摆尾、眨眼、点击弹跳等动画。
 * 所有绘制都在 300x300 的逻辑坐标系内完成，再按画布大小整体缩放。
 */
@Composable
fun PetStageView(
    state: PetState,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    reaction: Int = 0,
) {
    val transition = rememberInfiniteTransition(label = "petAnim")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val flap by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flap",
    )
    val sway by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "sway",
    )
    val blinkCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "blink",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )

    val eyeOpen = if (blinkCycle > 0.94f) 0.12f else 1f

    val bounce = androidx.compose.runtime.remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    // 每次成功互动时弹跳一下作为反馈
    LaunchedEffect(reaction) {
        if (reaction > 0) {
            bounce.animateTo(1.06f, tween(80))
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    scope.launch {
                        bounce.animateTo(1.07f, tween(90))
                        bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                    }
                    onTap()
                })
            }
    ) {
        val unit = size.minDimension / 300f
        scale(unit, unit, pivot = Offset.Zero) {
            if (state.stage == Stage.EGG) {
                drawEgg(state.species, state.incubation, sway)
            } else {
                scale(bounce.value, bounce.value, pivot = Offset(150f, 245f)) {
                    if (state.species == Species.DRAGON) {
                        drawDragon(state.stage, bob, flap, sway, eyeOpen, spin)
                    } else {
                        drawPhoenix(state.stage, bob, flap, sway, eyeOpen, spin)
                    }
                }
            }
        }
    }
}

/** 选蛋界面用的静态蛋预览 */
@Composable
fun EggPreview(species: Species, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eggPreview")
    val sway by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "sway",
    )
    Canvas(modifier = modifier.aspectRatio(1f)) {
        val unit = size.minDimension / 300f
        scale(unit, unit, pivot = Offset.Zero) {
            drawEgg(species, 38f, sway)
        }
    }
}

// ---------------------------------------------------------------------------
// 蛋
// ---------------------------------------------------------------------------

private fun eggPath(): Path = Path().apply {
    moveTo(150f, 58f)
    cubicTo(192f, 58f, 218f, 128f, 214f, 172f)
    cubicTo(211f, 212f, 186f, 240f, 150f, 240f)
    cubicTo(114f, 240f, 89f, 212f, 86f, 172f)
    cubicTo(82f, 128f, 108f, 58f, 150f, 58f)
    close()
}

private fun flamePath(cx: Float, cy: Float, s: Float): Path = Path().apply {
    moveTo(cx, cy - 16f * s)
    cubicTo(cx + 10f * s, cy - 4f * s, cx + 9f * s, cy + 12f * s, cx, cy + 12f * s)
    cubicTo(cx - 9f * s, cy + 12f * s, cx - 10f * s, cy - 4f * s, cx, cy - 16f * s)
    close()
}

internal fun DrawScope.drawEgg(species: Species, inc: Float, sway: Float) {
    val light: Color
    val dark: Color
    val outline: Color
    val glow: Color
    if (species == Species.DRAGON) {
        light = Color(0xFF8FE3D3); dark = Color(0xFF3FA796); outline = Color(0xFF2E8C7D); glow = Color(0xFFFFE9A8)
    } else {
        light = Color(0xFFFFD08A); dark = Color(0xFFF0764B); outline = Color(0xFFC9582F); glow = Color(0xFFFFE08A)
    }

    // 地面阴影
    drawOval(Color(0x22000000), topLeft = Offset(95f, 240f), size = Size(110f, 18f))

    // 快孵化时蛋会轻轻摇晃
    val wobble = if (inc >= 80f) (sway - 0.5f) * 8f else 0f

    rotate(wobble, pivot = Offset(150f, 240f)) {
        // 暖光
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.5f), Color.Transparent),
                center = Offset(150f, 155f),
                radius = 122f,
            ),
            radius = 122f,
            center = Offset(150f, 155f),
        )

        val egg = eggPath()
        drawPath(egg, Brush.verticalGradient(listOf(light, dark), startY = 58f, endY = 240f))
        drawPath(egg, outline, style = Stroke(width = 3f))

        // 高光
        rotate(-25f, pivot = Offset(124f, 110f)) {
            drawOval(Color.White.copy(alpha = 0.35f), topLeft = Offset(106f, 82f), size = Size(34f, 54f))
        }

        // 花纹
        if (species == Species.DRAGON) {
            val spots = listOf(
                Triple(128f, 112f, 5f), Triple(170f, 104f, 6f), Triple(150f, 150f, 7f),
                Triple(120f, 180f, 5f), Triple(178f, 172f, 5f), Triple(150f, 210f, 4f),
                Triple(136f, 90f, 3.5f),
            )
            for ((x, y, r) in spots) {
                drawCircle(Color(0xFFE9B949), radius = r, center = Offset(x, y))
                drawCircle(Color(0xFFFFE08A), radius = r * 0.5f, center = Offset(x - r * 0.2f, y - r * 0.2f))
            }
        } else {
            drawPath(flamePath(150f, 118f, 1.1f), Color(0xFFFFE9A0).copy(alpha = 0.9f))
            drawPath(flamePath(126f, 172f, 0.8f), Color(0xFFFFE9A0).copy(alpha = 0.85f))
            drawPath(flamePath(176f, 170f, 0.85f), Color(0xFFFFE9A0).copy(alpha = 0.85f))
            drawPath(flamePath(150f, 206f, 0.55f), Color(0xFFFFE9A0).copy(alpha = 0.8f))
        }

        // 裂纹（随孵化进度出现）
        val cracks = listOf(
            Pair(30f, listOf(Offset(176f, 84f), Offset(166f, 96f), Offset(176f, 104f), Offset(166f, 116f))),
            Pair(55f, listOf(Offset(108f, 148f), Offset(122f, 156f), Offset(112f, 168f), Offset(124f, 178f))),
            Pair(80f, listOf(Offset(140f, 198f), Offset(152f, 206f), Offset(142f, 216f), Offset(156f, 224f))),
        )
        for ((threshold, pts) in cracks) {
            if (inc >= threshold) {
                val p = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                }
                drawPath(p, Color(0xFFFFF3B0), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(p, Color(0xFF5B3A22), style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 龙
// ---------------------------------------------------------------------------

private fun DrawScope.drawDragon(
    stage: Stage,
    bob: Float,
    flap: Float,
    sway: Float,
    eyeOpen: Float,
    spin: Float,
) {
    val scaleF = when (stage) {
        Stage.BABY -> 0.80f
        Stage.TEEN -> 0.90f
        Stage.ADULT -> 1.0f
        Stage.LEGEND -> 1.05f
        else -> 0.80f
    }
    val bobY = (bob - 0.5f) * 10f
    val flapAngle = (flap - 0.5f) * 16f
    val tailSway = (sway - 0.5f) * 10f

    // 地面阴影
    drawOval(Color(0x1A000000), topLeft = Offset(92f, 244f), size = Size(116f, 16f))

    // 传说期光环 + 环绕星光
    if (stage == Stage.LEGEND) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FFD45C), Color.Transparent),
                center = Offset(150f, 165f),
                radius = 135f,
            ),
            radius = 135f,
            center = Offset(150f, 165f),
        )
        for (i in 0 until 6) {
            val ang = (spin * 360f + i * 60f) * PI.toFloat() / 180f
            val cx = 150f + cos(ang) * 108f
            val cy = 165f + sin(ang) * 80f
            drawSparkle(Offset(cx, cy), 7f, Color(0xFFFFE082))
        }
    }

    translate(top = bobY) {
        scale(scaleF, scaleF, pivot = Offset(150f, 245f)) {
            rotate(tailSway, pivot = Offset(190f, 205f)) { drawDragonTail() }

            rotate(-flapAngle, pivot = Offset(184f, 152f)) { drawDragonWing(mirror = false) }
            rotate(flapAngle, pivot = Offset(116f, 152f)) { drawDragonWing(mirror = true) }

            // 身体
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFF6FDCC8), Color(0xFF2F9E8F)), startY = 126f, endY = 250f),
                topLeft = Offset(92f, 128f),
                size = Size(116f, 120f),
            )
            // 肚皮
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF8E7), Color(0xFFF6E3B8)), startY = 160f, endY = 250f),
                topLeft = Offset(116f, 160f),
                size = Size(68f, 84f),
            )
            for (y in listOf(186f, 204f, 222f)) {
                drawArc(
                    color = Color(0xFFE3C88F),
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(128f, y - 8f),
                    size = Size(44f, 16f),
                    style = Stroke(3f, cap = StrokeCap.Round),
                )
            }
            // 小手
            rotate(-18f, pivot = Offset(108f, 192f)) {
                drawOval(Color(0xFF39A997), topLeft = Offset(92f, 172f), size = Size(30f, 42f))
            }
            rotate(18f, pivot = Offset(192f, 192f)) {
                drawOval(Color(0xFF39A997), topLeft = Offset(178f, 172f), size = Size(30f, 42f))
            }

            drawDragonHead(stage, eyeOpen, sway)
        }
    }
}

private fun DrawScope.drawDragonTail() {
    val tail = Path().apply {
        moveTo(196f, 208f)
        cubicTo(236f, 216f, 254f, 192f, 246f, 158f)
    }
    drawPath(tail, Color(0xFF2B9484), style = Stroke(16f, cap = StrokeCap.Round))
    drawPath(tail, Color(0xFF3FB3A0), style = Stroke(10f, cap = StrokeCap.Round))
    val tip = Path().apply {
        moveTo(246f, 140f)
        cubicTo(258f, 150f, 260f, 164f, 246f, 174f)
        cubicTo(232f, 164f, 234f, 150f, 246f, 140f)
        close()
    }
    drawPath(tip, Color(0xFFF4C152))
}

private fun DrawScope.drawDragonWing(mirror: Boolean) {
    fun x(v: Float) = if (mirror) 300f - v else v
    val path = Path().apply {
        moveTo(x(182f), 156f)
        cubicTo(x(212f), 108f, x(252f), 94f, x(262f), 126f)
        cubicTo(x(250f), 130f, x(248f), 140f, x(256f), 150f)
        cubicTo(x(240f), 148f, x(232f), 156f, x(234f), 168f)
        cubicTo(x(216f), 160f, x(202f), 170f, x(196f), 182f)
        close()
    }
    drawPath(
        path,
        Brush.verticalGradient(listOf(Color(0xFF4FC6B2), Color(0xFF2B9484)), startY = 94f, endY = 182f),
    )
    drawPath(path, Color(0xFFF4C152), style = Stroke(2.5f, join = StrokeJoin.Round))
    val bone = Path().apply {
        moveTo(x(192f), 160f)
        cubicTo(x(212f), 140f, x(232f), 132f, x(252f), 128f)
    }
    drawPath(bone, Color(0x99F4C152), style = Stroke(2f, cap = StrokeCap.Round))
}

private fun DrawScope.drawDragonHead(stage: Stage, eyeOpen: Float, sway: Float) {
    val headTilt = (sway - 0.5f) * 3f

    // 龙角
    val hornL = Path().apply { moveTo(124f, 80f); cubicTo(110f, 62f, 106f, 46f, 114f, 30f) }
    val hornR = Path().apply { moveTo(176f, 80f); cubicTo(190f, 62f, 194f, 46f, 186f, 30f) }
    for (h in listOf(hornL, hornR)) {
        drawPath(h, Color(0xFFD99A2B), style = Stroke(13f, cap = StrokeCap.Round))
        drawPath(h, Color(0xFFF6C453), style = Stroke(8f, cap = StrokeCap.Round))
    }

    rotate(headTilt, pivot = Offset(150f, 150f)) {
        // 耳朵
        val earL = Path().apply { moveTo(102f, 98f); lineTo(80f, 88f); lineTo(98f, 114f); close() }
        val earR = Path().apply { moveTo(198f, 98f); lineTo(220f, 88f); lineTo(202f, 114f); close() }
        drawPath(earL, Color(0xFF2F9E8F))
        drawPath(earR, Color(0xFF2F9E8F))

        // 头
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFF7AE4D0), Color(0xFF3BB2A1)), startY = 58f, endY = 164f),
            topLeft = Offset(96f, 58f),
            size = Size(108f, 108f),
        )
        // 吻部
        drawOval(Color(0xFFB9F3E6), topLeft = Offset(120f, 116f), size = Size(60f, 38f))
        drawCircle(Color(0xFF1F6E63), radius = 3f, center = Offset(139f, 128f))
        drawCircle(Color(0xFF1F6E63), radius = 3f, center = Offset(161f, 128f))
        val mouth = Path().apply { moveTo(138f, 142f); cubicTo(144f, 152f, 156f, 152f, 162f, 142f) }
        drawPath(mouth, Color(0xFF1F6E63), style = Stroke(3f, cap = StrokeCap.Round))

        // 腮红
        drawOval(Color(0x88FF8FA3), topLeft = Offset(102f, 124f), size = Size(18f, 11f))
        drawOval(Color(0x88FF8FA3), topLeft = Offset(180f, 124f), size = Size(18f, 11f))

        // 眼睛
        drawEye(Offset(128f, 106f), eyeOpen)
        drawEye(Offset(172f, 106f), eyeOpen)

        // 传说期皇冠
        if (stage == Stage.LEGEND) {
            val crown = Path().apply {
                moveTo(118f, 64f); lineTo(124f, 38f); lineTo(137f, 52f)
                lineTo(150f, 30f); lineTo(163f, 52f); lineTo(176f, 38f); lineTo(182f, 64f)
                close()
            }
            drawPath(crown, Color(0xFFFFD45C))
            drawPath(crown, Color(0xFFE0A62E), style = Stroke(2.5f, join = StrokeJoin.Round))
            drawCircle(Color(0xFFFF6B6B), radius = 4.5f, center = Offset(150f, 52f))
        }
    }
}

// ---------------------------------------------------------------------------
// 凤凰
// ---------------------------------------------------------------------------

private fun DrawScope.drawPhoenix(
    stage: Stage,
    bob: Float,
    flap: Float,
    sway: Float,
    eyeOpen: Float,
    spin: Float,
) {
    val scaleF = when (stage) {
        Stage.BABY -> 0.80f
        Stage.TEEN -> 0.90f
        Stage.ADULT -> 1.0f
        Stage.LEGEND -> 1.05f
        else -> 0.80f
    }
    val bobY = (bob - 0.5f) * 14f
    val flapAngle = (flap - 0.5f) * 18f
    val tailSway = (sway - 0.5f) * 12f

    drawOval(Color(0x1A000000), topLeft = Offset(98f, 246f), size = Size(104f, 14f))

    if (stage == Stage.LEGEND) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x70FFD45C), Color.Transparent),
                center = Offset(150f, 160f),
                radius = 135f,
            ),
            radius = 135f,
            center = Offset(150f, 160f),
        )
        for (i in 0 until 6) {
            val ang = (spin * 360f + i * 60f) * PI.toFloat() / 180f
            val cx = 150f + cos(ang) * 108f
            val cy = 160f + sin(ang) * 80f
            drawSparkle(Offset(cx, cy), 7f, Color(0xFFFFE082))
        }
    }

    translate(top = bobY) {
        scale(scaleF, scaleF, pivot = Offset(150f, 248f)) {
            rotate(tailSway, pivot = Offset(150f, 210f)) { drawPhoenixTail() }

            rotate(-flapAngle, pivot = Offset(186f, 158f)) { drawPhoenixWing(mirror = false) }
            rotate(flapAngle, pivot = Offset(114f, 158f)) { drawPhoenixWing(mirror = true) }

            // 身体
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFFF9E58), Color(0xFFE9563C)), startY = 128f, endY = 240f),
                topLeft = Offset(104f, 130f),
                size = Size(92f, 110f),
            )
            // 肚皮
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF6E3), Color(0xFFFBE2BC)), startY = 162f, endY = 236f),
                topLeft = Offset(127f, 164f),
                size = Size(46f, 62f),
            )

            drawPhoenixHead(eyeOpen, sway)
        }
    }
}

private fun DrawScope.drawPhoenixTail() {
    val feathers = listOf(
        Path().apply { moveTo(150f, 208f); cubicTo(114f, 222f, 86f, 248f, 88f, 280f) },
        Path().apply { moveTo(150f, 208f); cubicTo(148f, 238f, 142f, 262f, 150f, 286f) },
        Path().apply { moveTo(150f, 208f); cubicTo(186f, 222f, 214f, 248f, 212f, 280f) },
    )
    val mains = listOf(Color(0xFFFF8F3C), Color(0xFFFFA24D), Color(0xFFFF8F3C))
    for (i in feathers.indices) {
        drawPath(feathers[i], Color(0xFFD9482E), style = Stroke(15f, cap = StrokeCap.Round))
        drawPath(feathers[i], mains[i], style = Stroke(10f, cap = StrokeCap.Round))
    }
    // 羽尖的火焰
    drawPath(flamePath(88f, 282f, 0.8f), Color(0xFFFFD35C))
    drawPath(flamePath(150f, 288f, 0.9f), Color(0xFFFFE08A))
    drawPath(flamePath(212f, 282f, 0.8f), Color(0xFFFFD35C))
}

private fun DrawScope.drawPhoenixWing(mirror: Boolean) {
    fun x(v: Float) = if (mirror) 300f - v else v
    val path = Path().apply {
        moveTo(x(184f), 160f)
        cubicTo(x(214f), 116f, x(250f), 104f, x(264f), 128f)
        cubicTo(x(250f), 136f, x(252f), 148f, x(260f), 158f)
        cubicTo(x(242f), 156f, x(236f), 166f, x(240f), 178f)
        cubicTo(x(220f), 170f, x(206f), 176f, x(198f), 190f)
        close()
    }
    drawPath(
        path,
        Brush.verticalGradient(listOf(Color(0xFFFFA94F), Color(0xFFED5B3E)), startY = 104f, endY = 190f),
    )
    drawPath(path, Color(0xFFFFD35C), style = Stroke(2.5f, join = StrokeJoin.Round))
    val line = Path().apply {
        moveTo(x(196f), 164f)
        cubicTo(x(216f), 144f, x(236f), 136f, x(256f), 132f)
    }
    drawPath(line, Color(0x99FFE08A), style = Stroke(2f, cap = StrokeCap.Round))
}

private fun DrawScope.drawPhoenixHead(eyeOpen: Float, sway: Float) {
    val crestSway = (sway - 0.5f) * 8f
    rotate(crestSway, pivot = Offset(150f, 76f)) {
        // 三簇火焰冠羽
        rotate(-30f, pivot = Offset(134f, 74f)) {
            drawPath(flamePath(134f, 46f, 1.15f), Color(0xFFE04E2E))
            drawPath(flamePath(134f, 49f, 0.82f), Color(0xFFFFC24A))
        }
        rotate(30f, pivot = Offset(166f, 74f)) {
            drawPath(flamePath(166f, 46f, 1.15f), Color(0xFFE04E2E))
            drawPath(flamePath(166f, 49f, 0.82f), Color(0xFFFFC24A))
        }
        drawPath(flamePath(150f, 42f, 1.5f), Color(0xFFE04E2E))
        drawPath(flamePath(150f, 46f, 1.1f), Color(0xFFFFC24A))
        drawPath(flamePath(150f, 49f, 0.62f), Color(0xFFFFE08A))
    }

    // 头
    drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFB36B), Color(0xFFF2603F)), startY = 68f, endY = 152f),
        topLeft = Offset(108f, 68f),
        size = Size(84f, 84f),
    )
    // 脸颊羽簇
    val tuftL = Path().apply { moveTo(112f, 100f); lineTo(94f, 96f); lineTo(110f, 116f); close() }
    val tuftR = Path().apply { moveTo(188f, 100f); lineTo(206f, 96f); lineTo(190f, 116f); close() }
    drawPath(tuftL, Color(0xFFF2603F))
    drawPath(tuftR, Color(0xFFF2603F))

    // 喙
    val beak = Path().apply { moveTo(138f, 118f); lineTo(162f, 118f); lineTo(150f, 140f); close() }
    drawPath(beak, Color(0xFFFFC94D))
    drawPath(beak, Color(0xFFE0A62E), style = Stroke(2f, join = StrokeJoin.Round))

    // 眼睛
    drawEye(Offset(132f, 106f), eyeOpen)
    drawEye(Offset(168f, 106f), eyeOpen)

    // 腮红
    drawOval(Color(0x88FF8FA3), topLeft = Offset(108f, 122f), size = Size(16f, 10f))
    drawOval(Color(0x88FF8FA3), topLeft = Offset(176f, 122f), size = Size(16f, 10f))
}

// ---------------------------------------------------------------------------
// 通用部件
// ---------------------------------------------------------------------------

private fun DrawScope.drawEye(c: Offset, open: Float) {
    if (open < 0.3f) {
        drawLine(
            color = Color(0xFF17332F),
            start = Offset(c.x - 9f, c.y),
            end = Offset(c.x + 9f, c.y),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )
    } else {
        drawOval(
            color = Color.White,
            topLeft = Offset(c.x - 11f, c.y - 12f * open),
            size = Size(22f, 24f * open),
        )
        drawCircle(Color(0xFF17332F), radius = 7.5f * open, center = Offset(c.x, c.y))
        drawCircle(Color.White, radius = 2.6f, center = Offset(c.x + 3f, c.y - 3f))
    }
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        lineTo(c.x + r * 0.32f, c.y - r * 0.32f)
        lineTo(c.x + r, c.y)
        lineTo(c.x + r * 0.32f, c.y + r * 0.32f)
        lineTo(c.x, c.y + r)
        lineTo(c.x - r * 0.32f, c.y + r * 0.32f)
        lineTo(c.x - r, c.y)
        lineTo(c.x - r * 0.32f, c.y - r * 0.32f)
        close()
    }
    drawPath(p, color)
}
