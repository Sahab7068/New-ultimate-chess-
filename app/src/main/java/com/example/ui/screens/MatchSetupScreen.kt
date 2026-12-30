package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.ai.AiDifficulty
import com.example.chess.data.BoardThemes
import com.example.chess.data.GameSettings
import com.example.chess.engine.ColorSide
import com.example.ui.GameModeType
import com.example.ui.TIME_PRESETS
import com.example.ui.TimeControlPreset
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MatchSetupScreen(
    mode: GameModeType,
    settings: GameSettings,
    currentCampaignLevel: Int,
    unlockedThemeIds: Set<String>,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onStartMatch: (GameModeType, AiDifficulty, TimeControlPreset, ColorSide, Int?, Int?) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    val activeLevelNum = currentCampaignLevel.coerceIn(1, AiDifficulty.entries.size)
    // Default to Easy level on launch; player can tap any level to change it
    var chosenDifficulty by remember { mutableStateOf(AiDifficulty.EASY) }

    var chosenTime by remember { mutableStateOf(TIME_PRESETS[4]) } // 10 min default
    var chosenSide by remember { mutableStateOf(ColorSide.WHITE) }
    var useCustomClock by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableIntStateOf(7) }
    var customIncrement by remember { mutableIntStateOf(5) }
    var selectedMode by remember { mutableStateOf(mode) }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(selectedMode.title(hi), style = MaterialTheme.typography.headlineMedium, color = RoyalGold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Game Mode Selector
            Text(if (hi) "गेम मोड चुनें" else "Game Mode", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    GameModeType.VS_COMPUTER,
                    GameModeType.TWO_PLAYER_LOCAL,
                    GameModeType.PRACTICE,
                    GameModeType.TRAINING,
                    GameModeType.TOURNAMENT,
                    GameModeType.CASUAL,
                    GameModeType.RANKED,
                    GameModeType.SPECTATOR
                ).forEach { m ->
                    FilterChip(
                        selected = selectedMode == m,
                        onClick = { selectedMode = m },
                        label = { Text(m.title(hi)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold.copy(alpha = 0.25f),
                            selectedLabelColor = RoyalGold
                        )
                    )
                }
            }

            // Interactive Level Selector (Easy default — player can pick any level!)
            if (selectedMode.usesAi || selectedMode == GameModeType.SPECTATOR) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (hi) "कठिनाई स्तर चुनें (${chosenDifficulty.title(true)})"
                            else "Choose Level (${chosenDifficulty.title(false)})",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalGold
                        )
                        Text(
                            if (hi) "डिफ़ॉल्ट रूप से खेल आसान (Easy) स्तर पर शुरू होता है — नीचे से कोई भी लेवल चुन सकते हैं।"
                            else "By default the game starts on Easy — tap any tier below to set your preferred level anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        AiDifficulty.entries.forEach { tier ->
                            val isSelected = tier == chosenDifficulty
                            val isCompleted = tier.levelNumber < activeLevelNum
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            isSelected -> HoloCyan.copy(alpha = 0.22f)
                                            isCompleted -> EmeraldVictory.copy(alpha = 0.12f)
                                            else -> Color.White.copy(alpha = 0.04f)
                                        },
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { chosenDifficulty = tier }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("setup_level_${tier.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(
                                            when {
                                                isSelected -> RoyalGold.copy(alpha = 0.30f)
                                                isCompleted -> EmeraldVictory.copy(alpha = 0.25f)
                                                else -> Color.White.copy(alpha = 0.08f)
                                            },
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isSelected -> Text("${tier.levelNumber}", color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                                        isCompleted -> Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldVictory, modifier = Modifier.size(18.dp))
                                        else -> Text("${tier.levelNumber}", color = Color.LightGray, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Level ${tier.levelNumber} • ${tier.title(hi)} (${tier.approxElo})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) RoyalGold else Color.White
                                    )
                                    Text(
                                        tier.description(hi),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) HoloCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Team Side Selector
            if (selectedMode.usesAi) {
                Text(if (hi) "अपनी टीम चुनें" else "Choose Your Army", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple(ColorSide.WHITE, if (hi) "सफेद / नीला" else "White / Blue", HoloCyan),
                        Triple(ColorSide.BLACK, if (hi) "काला / लाल" else "Black / Red", Color(0xFFFF6B4A))
                    ).forEach { (side, label, tint) ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (chosenSide == side) tint.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = BorderStroke(if (chosenSide == side) 2.dp else 1.dp, if (chosenSide == side) tint else Color.Transparent),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { chosenSide = side }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.titleMedium, color = tint)
                                Text(
                                    if (side == ColorSide.WHITE) if (hi) "पहली चाल" else "Moves first" else if (hi) "दूसरी चाल" else "Moves second",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Chess Clock Presets + Custom Time
            Text(if (hi) "शतरंज घड़ी / समय सीमा" else "Chess Clock & Time Control", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TIME_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = !useCustomClock && chosenTime.id == preset.id,
                        onClick = { useCustomClock = false; chosenTime = preset },
                        label = { Text(if (preset.incrementSeconds > 0) "${preset.label}+${preset.incrementSeconds}" else preset.label) }
                    )
                }
                FilterChip(
                    selected = useCustomClock,
                    onClick = { useCustomClock = true },
                    label = { Text(if (hi) "कस्टम" else "Custom") }
                )
            }
            if (useCustomClock) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(if (hi) "मिनट: $customMinutes मिनट" else "Minutes per side: $customMinutes min")
                        Slider(value = customMinutes.toFloat(), onValueChange = { customMinutes = it.toInt() }, valueRange = 1f..60f)
                        Text(if (hi) "इंक्रीमेंट: +$customIncrement सेकंड" else "Increment per move: +$customIncrement sec")
                        Slider(value = customIncrement.toFloat(), onValueChange = { customIncrement = it.toInt() }, valueRange = 0f..30f)
                    }
                }
            }

            // Unlocked Board Themes Strip
            Text(if (hi) "बोर्ड वातावरण (अनलॉक थीम)" else "Battlefield Theme", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BoardThemes.ALL.filter { it.id in unlockedThemeIds }.forEach { t ->
                    FilterChip(
                        selected = settings.selectedThemeId == t.id,
                        onClick = { onSelectTheme(t.id) },
                        label = { Text(t.name(hi)) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onStartMatch(
                        selectedMode,
                        chosenDifficulty,
                        chosenTime,
                        chosenSide,
                        if (useCustomClock) customMinutes else null,
                        if (useCustomClock) customIncrement else null
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_match_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (selectedMode.usesAi) {
                        if (hi) "${chosenDifficulty.title(true)} खेल शुरू करें" else "PLAY ${chosenDifficulty.title(false).uppercase()}"
                    } else {
                        if (hi) "युद्ध शुरू करें" else "START BATTLE"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
