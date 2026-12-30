package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.data.BoardThemeSpec
import com.example.chess.data.BoardThemes
import com.example.chess.data.ChessContentCatalog
import com.example.chess.data.GameSettings
import com.example.chess.data.MatchHistoryEntity
import com.example.chess.data.PlayerProfileEntity
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    settings: GameSettings,
    profile: PlayerProfileEntity,
    matches: List<MatchHistoryEntity>,
    completedLessons: Int,
    solvedPuzzles: Int,
    onBack: () -> Unit,
    onSaveProfile: (String, Int) -> Unit,
    onReplayMatchPgn: (String) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var avatarIdx by remember(profile.avatarIndex) { mutableIntStateOf(profile.avatarIndex) }
    val winPct = if (profile.totalMatches == 0) 0 else (profile.wins * 100 / profile.totalMatches)
    val badges = remember(profile.unlockedBadgeIdsCsv) { profile.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toSet() }
    val avatarColors = listOf(HoloCyan, RoyalGold, EmeraldVictory, CrimsonEmber, Color(0xFFC084FC), Color(0xFF38BDF8), Color(0xFFFB923C), Color(0xFFF472B6))

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "प्रोफ़ाइल व आँकड़े" else "Profile & Stats", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(56.dp).background(avatarColors[avatarIdx % avatarColors.size].copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = avatarColors[avatarIdx % avatarColors.size], modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text("ID: ${profile.playerCode}  •  Rating ${profile.rating} (Peak ${profile.highestRating})", color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(24) },
                            label = { Text(if (hi) "खिलाड़ी का नाम" else "Player Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            avatarColors.forEachIndexed { idx, col ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(col.copy(alpha = if (avatarIdx == idx) 0.85f else 0.28f), CircleShape)
                                        .clickable { avatarIdx = idx }
                                )
                            }
                        }
                        Button(onClick = { onSaveProfile(nameInput, avatarIdx) }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss)) {
                            Text(if (hi) "प्रोफ़ाइल सहेजें" else "Save Identity", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard(if (hi) "मैच" else "Matches", "${profile.totalMatches}", HoloCyan, Modifier.weight(1f))
                    StatCard(if (hi) "जीत%" else "Win %", "$winPct%", EmeraldVictory, Modifier.weight(1f))
                    StatCard(if (hi) "स्ट्रीक" else "Streak", "${profile.dailyStreak}d", RoyalGold, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard(if (hi) "जीत" else "Wins", "${profile.wins}", EmeraldVictory, Modifier.weight(1f))
                    StatCard(if (hi) "हार" else "Losses", "${profile.losses}", CrimsonEmber, Modifier.weight(1f))
                    StatCard(if (hi) "ड्रॉ" else "Draws", "${profile.draws}", Color.LightGray, Modifier.weight(1f))
                }
            }
            item {
                Text(
                    if (hi) "सीखना: $completedLessons/17  •  पज़ल: $solvedPuzzles/18  •  बैज: ${badges.size}/${ChessContentCatalog.ACHIEVEMENTS.size}"
                    else "Lessons: $completedLessons/17  •  Puzzles: $solvedPuzzles/18  •  Badges: ${badges.size}/${ChessContentCatalog.ACHIEVEMENTS.size}",
                    color = HoloCyan,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            item {
                Text(if (hi) "उपलब्धि बैज" else "Achievement Badges", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChessContentCatalog.ACHIEVEMENTS.forEach { b ->
                        val earned = b.id in badges
                        Surface(
                            color = if (earned) RoyalGold.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (earned) RoyalGold else Color.Gray.copy(alpha = 0.3f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WorkspacePremium, null, tint = if (earned) RoyalGold else Color.Gray, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(b.title(hi), color = if (earned) Color.White else Color.Gray, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            item {
                Text(if (hi) "मैच इतिहास (${matches.size})" else "Match History (${matches.size})", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
            }
            if (matches.isEmpty()) {
                item {
                    Text(if (hi) "अभी कोई मैच इतिहास नहीं है — खेलकर शुरू करें!" else "No matches played yet. Start a battle!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(matches, key = { it.id }) { m ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.whiteName} vs ${m.blackName}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("${m.modeLabel} • ${m.resultLabel} • ${m.totalMoves} plies", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onReplayMatchPgn(m.pgn) }) {
                                Icon(Icons.Rounded.History, "Replay", tint = HoloCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsScreen(
    settings: GameSettings,
    profile: PlayerProfileEntity,
    onBack: () -> Unit,
    onClaimDaily: () -> Unit,
    onWatchRewardedAd: (Activity) -> Unit,
    onSelectOrUnlockTheme: (BoardThemeSpec) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    val activity = LocalContext.current as? Activity
    val unlocked = remember(profile.unlockedThemeIdsCsv) { profile.unlockedThemeIdsCsv.split(',').toSet() }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "इनाम और 3D थीम" else "Rewards & 3D Themes", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, null, tint = RoyalGold)
                                Spacer(Modifier.width(4.dp))
                                Text("${profile.stars} Stars", color = RoyalGold, style = MaterialTheme.typography.titleLarge)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = HoloCyan)
                                Spacer(Modifier.width(4.dp))
                                Text("${profile.xpPoints} XP", color = HoloCyan, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onClaimDaily, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.CardGiftcard, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (hi) "दैनिक इनाम" else "Daily Gift")
                            }
                            OutlinedButton(
                                onClick = { if (activity != null) onWatchRewardedAd(activity) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayCircle, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (hi) "वीडियो बोनस" else "Ad +2★ (Opt)")
                            }
                        }
                        Text(
                            if (hi) "कोई जुआ या लूट बॉक्स नहीं। सभी सीखने के पाठ और मुख्य गेम 100% मुफ्त हैं।"
                            else "Zero loot boxes or paid gambling. Core chess & academy stay 100% free; ads are optional.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Text(if (hi) "10 बोर्ड वातावरण" else "10 Battlefield Environments", style = MaterialTheme.typography.titleLarge, color = RoyalGold) }

            items(BoardThemes.ALL, key = { it.id }) { theme ->
                val isUnlocked = theme.id in unlocked
                val isEquipped = settings.selectedThemeId == theme.id
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(if (isEquipped) 2.dp else 1.dp, if (isEquipped) RoyalGold else theme.moatShimmer.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectOrUnlockTheme(theme) }
                ) {
                    Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(modifier = Modifier.size(46.dp)) {
                            Box(modifier = Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
                            Box(modifier = Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(theme.name(hi), style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(theme.subtitleEn, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when {
                            isEquipped -> Icon(Icons.Rounded.CheckCircle, "Equipped", tint = EmeraldVictory)
                            isUnlocked -> Text(if (hi) "चुनें" else "Equip", color = HoloCyan, style = MaterialTheme.typography.labelLarge)
                            else -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lock, null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("${theme.unlockStars}★", color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), border = BorderStroke(1.dp, color.copy(alpha = 0.35f))) {
        Column(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
