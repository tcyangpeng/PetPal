package com.tcyangpeng.petpal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tcyangpeng.petpal.game.Species

@Composable
fun OnboardingScreen(onStart: (Species, String) -> Unit) {
    var selected by remember { mutableStateOf(Species.DRAGON) }
    var name by remember { mutableStateOf("") }
    val palette = speciesPalette(selected)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                "PetPal",
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                color = palette.primary,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text("领养一颗蛋，陪伴它长大", fontSize = 14.sp, color = Color(0xFF7A7385))
            Spacer(Modifier.height(26.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Species.entries.forEach { sp ->
                    EggChoiceCard(
                        species = sp,
                        selected = sp == selected,
                        onClick = { selected = sp },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                speciesIntro(selected),
                fontSize = 13.sp,
                color = Color(0xFF6B6475),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 8) name = it },
                label = { Text("给它取个名字") },
                placeholder = { Text(selected.defaultName) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    focusedLabelColor = palette.primary,
                    cursorColor = palette.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(palette.primary, palette.accent)))
                    .clickable { onStart(selected, name.ifBlank { selected.defaultName }) },
                contentAlignment = Alignment.Center,
            ) {
                Text("开始孵化 🥚", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "提示：宠物需要持续喂食，否则会饿死并化作新的蛋——\n凤凰称之为「涅槃」，龙称之为「重生」。",
                fontSize = 11.sp,
                color = Color(0xFF9A93A8),
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun EggChoiceCard(
    species: Species,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = speciesPalette(species)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = if (selected) 1f else 0.72f))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) pal.primary else Color(0x1A000000),
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EggPreview(species = species, modifier = Modifier.fillMaxWidth(0.86f))
        Spacer(Modifier.height(4.dp))
        Text(
            species.eggLabel,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = if (selected) pal.primary else Color(0xFF4A4554),
        )
        Text(species.tagline, fontSize = 10.sp, color = Color(0xFF8A8395), maxLines = 1)
    }
}

private fun speciesIntro(species: Species): String = when (species) {
    Species.DRAGON -> "龙：传说中的神兽，性情沉稳。生命耗尽后龙魂不灭，将「重生」为一枚新的龙蛋。"
    Species.PHOENIX -> "凤凰：浴火而生的灵鸟，热情灵动。生命耗尽后会于烈焰中「涅槃」，化作新的凤蛋。"
}
