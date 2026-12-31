package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.chess.data.AppLanguage
import com.example.chess.data.GameSettings
import com.example.chess.data.PlayerProfileEntity
import com.example.ui.AppRoute
import com.example.ui.GameModeType
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

private data class HomeTile(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val subEn: String,
    val subHi: String,
    val icon: ImageVector,
    val accent: Color,
    val action: () -> Unit
)

@Composable
fun HomeScreen(
    settings: GameSettings,
    profile: PlayerProfileEntity,
    onOpenMode: (GameModeType) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onOpenDailyPuzzle: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleKidsMode: () -> Unit
) {
    val hi = settings.isHindi

    val tiles = listOf(
        HomeTile("comp", "Play Computer", "कंप्यूटर से खेलें", "Level ${profile.currentCampaignLevel}/8", "लेवल ${profile.currentCampaignLevel}/8", Icons.Rounded.SmartToy, HoloCyan) {
            onOpenMode(GameModeType.VS_COMPUTER)
        },
        HomeTile("two", "Two Player", "दो खिलाड़ी", "Offline Local", "ऑफ़लाइन पास-एंड-प्ले", Icons.Rounded.Group, EmeraldVictory) {
            onOpenMode(GameModeType.TWO_PLAYER_LOCAL)
        },
        HomeTile("online", "Online Chess", "ऑनलाइन शतरंज", "Rooms & Friends", "रूम व मित्र", Icons.Rounded.Public, Color(0xFF60A5FA)) {
            onNavigate(AppRoute.ONLINE_HUB)
        },
        HomeTile("learn", "Learn Chess", "शतरंज सीखें", "17 Lessons", "17 पाठ", Icons.Rounded.School, RoyalGold) {
            onNavigate(AppRoute.ACADEMY)
        },
        HomeTile("puzzles", "Chess Puzzles", "पज़ल मोड", "18 Tactics", "18 रणनीतियाँ", Icons.Rounded.Extension, Color(0xFFC084FC)) {
            onNavigate(AppRoute.PUZZLES)
        },
        HomeTile("daily", "Daily Challenge", "दैनिक चुनौती", "Streak +XP", "रोज़ाना इनाम", Icons.Rounded.CalendarToday, CrimsonEmber) {
            onOpenDailyPuzzle()
        },
        HomeTile("tourn", "Tournament", "टूर्नामेंट", "Cup Bracket", "कप मुकाबला", Icons.Rounded.EmojiEvents, RoyalGold) {
            onOpenMode(GameModeType.TOURNAMENT)
        },
        HomeTile("replay", "Replay & Analysis", "रीप्ले व विश्लेषण", "PGN & Graph", "मूव समीक्षा", Icons.Rounded.History, HoloCyan) {
            onNavigate(AppRoute.ANALYSIS)
        },
        HomeTile("profile", "My Profile", "मेरी प्रोफ़ाइल", "Rating ${profile.rating}", "रेटिंग ${profile.rating}", Icons.Rounded.Person, Color(0xFF34D399)) {
            onNavigate(AppRoute.PROFILE)
        },
        HomeTile("rewards", "My Rewards", "मेरे इनाम", "10 3D Themes", "10 3D थीम", Icons.Rounded.WorkspacePremium, RoyalGold) {
            onNavigate(AppRoute.REWARDS)
        },
        HomeTile("settings", "Settings", "सेटिंग्स", "Audio, 3D, Ads", "आवाज़ व 3D", Icons.Rounded.Settings, Color(0xFF94A3B8)) {
            onNavigate(AppRoute.SETTINGS)
        },
        HomeTile("kids", if (settings.kidsMode) "Kids Mode ON" else "Kids Mode", if (settings.kidsMode) "किड्स मोड चालू" else "किड्स मोड", "Safe Play", "सुरक्षित खेल", Icons.Rounded.ChildCare, Color(0xFFFBBF24)) {
            onToggleKidsMode()
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1829), Color(0xFF0F253E), MidnightAbyss)
                )
            )
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top stats & quick toggles
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${profile.stars}", style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                                Spacer(Modifier.width(10.dp))
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HoloCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${profile.xpPoints} XP", style = MaterialTheme.typography.labelSmall, color = HoloCyan)
                                Spacer(Modifier.width(10.dp))
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = EmeraldVictory, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "LVL ${profile.currentCampaignLevel}/8",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldVictory,
                                    modifier = Modifier.testTag("home_level_badge")
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.language == AppLanguage.HINDI,
                            onClick = onToggleLanguage,
                            label = { Text(if (hi) "हिन्दी" else "EN / हि", maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HoloCyan.copy(alpha = 0.25f),
                                selectedLabelColor = HoloCyan
                            ),
                            modifier = Modifier.testTag("language_toggle_chip")
                        )
                    }
                }
            }

            // Hero Courtyard Battlefield Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_home_hero) else null
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_home_hero,
                            contentDescription = "Ultimate Funny 3D Chess World Battlefield",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xAA07111E),
                                            Color(0xEB07111E)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            if (settings.kidsMode) {
                                Surface(
                                    color = EmeraldVictory.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, EmeraldVictory)
                                ) {
                                    Text(
                                        if (hi) "किड्स सेफ मोड" else "KIDS SAFE MODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldVictory,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = if (hi) "अल्टीमेट फनी 3D शतरंज वर्ल्ड" else "Ultimate Funny 3D Chess World",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hi) "होलोग्राफिक 3D योद्धाओं के साथ जीवंत युद्धभूमि" else "3D holographic humanoid warriors on the royal courtyard",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD5E4F5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onOpenMode(GameModeType.VS_COMPUTER) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("play_chess_cta")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (hi) "शतरंज खेलें" else "PLAY CHESS",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Section Title
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = if (hi) "गेम मोड और अकादमी" else "Modes & Kingdom",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalGold,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }

            // Full 12 Interactive Mode Tiles
            items(tiles, key = { it.id }) { tile ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)),
                    border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_tile_${tile.id}")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { tile.action() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(tile.accent.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(tile.icon, contentDescription = tile.titleEn, tint = tile.accent, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hi) tile.titleHi else tile.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hi) tile.subHi else tile.subEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
