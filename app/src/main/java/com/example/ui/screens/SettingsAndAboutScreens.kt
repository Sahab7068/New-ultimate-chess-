package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.chess.audio.SoundEvent
import com.example.chess.data.AppLanguage
import com.example.chess.data.GameSettings
import com.example.chess.data.GraphicsQuality
import com.example.chess.data.PieceRenderStyle
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: GameSettings,
    loadedSfxCount: Int,
    missingAssets: List<String>,
    onBack: () -> Unit,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit,
    onTestSound: (SoundEvent) -> Unit,
    onOpenPrivacyAbout: () -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    val ageGroups = listOf("3–5", "6–8", "9–12", "13–15", "16+")

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "सेटिंग्स" else "Settings", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(if (hi) "भाषा और आयु मोड" else "Language & Audience") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settings.language == AppLanguage.ENGLISH, onClick = { onUpdate { it.copy(language = AppLanguage.ENGLISH) } }, label = { Text("English") })
                    FilterChip(selected = settings.language == AppLanguage.HINDI, onClick = { onUpdate { it.copy(language = AppLanguage.HINDI) } }, label = { Text("हिन्दी") })
                }
                SwitchRow(if (hi) "किड्स सेफ मोड (विज्ञापन सुरक्षित)" else "Kids Mode (Safe Ads, No Interstitials)", settings.kidsMode) { v ->
                    onUpdate { it.copy(kidsMode = v) }
                }
                Text(if (hi) "आयु वर्ग" else "Target Age Group", style = MaterialTheme.typography.labelLarge, color = HoloCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ageGroups.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = settings.ageGroupIndex == idx,
                            onClick = { onUpdate { it.copy(ageGroupIndex = idx, kidsMode = idx <= 2) } },
                            label = { Text(label) }
                        )
                    }
                }
            }

            SectionCard(if (hi) "साउंड इफेक्ट, म्यूज़िक व आवाज़" else "Audio, Music & Voice Guidance") {
                SwitchRow(if (hi) "साउंड इफेक्ट (आपके MP3)" else "Sound Effects (Supplied MP3s)", settings.soundEnabled) { v -> onUpdate { it.copy(soundEnabled = v) } }
                Text("SFX Volume: ${(settings.sfxVolume * 100).toInt()}%")
                Slider(value = settings.sfxVolume, onValueChange = { v -> onUpdate { it.copy(sfxVolume = v) } })
                SwitchRow(if (hi) "बैकग्राउंड म्यूज़िक" else "Background Music", settings.musicEnabled) { v -> onUpdate { it.copy(musicEnabled = v) } }
                Text("Music Volume: ${(settings.musicVolume * 100).toInt()}%")
                Slider(value = settings.musicVolume, onValueChange = { v -> onUpdate { it.copy(musicVolume = v) } })
                SwitchRow(if (hi) "आवाज़ निर्देश (हिन्दी/English)" else "Voice Guidance (TTS + Voice Clips)", settings.voiceGuidanceEnabled) { v -> onUpdate { it.copy(voiceGuidanceEnabled = v) } }
                SwitchRow(if (hi) "वाइब्रेशन" else "Haptic Vibration", settings.vibrationEnabled) { v -> onUpdate { it.copy(vibrationEnabled = v) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onTestSound(SoundEvent.PIECE_CAPTURE) }) {
                        Icon(Icons.Rounded.VolumeUp, null)
                        Text(" Test Capture")
                    }
                    OutlinedButton(onClick = { onTestSound(SoundEvent.WIN_SCREEN) }) {
                        Text("Test Win")
                    }
                }
                Text(
                    "Loaded $loadedSfxCount supplied audio asset(s). Optional unprovided slots: ${if (missingAssets.isEmpty()) "None" else missingAssets.joinToString()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SectionCard(if (hi) "3D ग्राफिक्स व कैमरा" else "3D Graphics, Camera & Pieces") {
                SwitchRow(if (hi) "3D बोर्ड मोड (बंद = 2D टॉप-व्यू)" else "3D Courtyard Mode (Off = 2D Top View)", settings.is3DMode) { v -> onUpdate { it.copy(is3DMode = v) } }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        FilterChip(selected = settings.graphicsQuality == q, onClick = { onUpdate { it.copy(graphicsQuality = q) } }, label = { Text(q.name) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settings.pieceStyle == PieceRenderStyle.HOLOGRAPHIC_HUMANOID, onClick = { onUpdate { it.copy(pieceStyle = PieceRenderStyle.HOLOGRAPHIC_HUMANOID) } }, label = { Text("Holographic Humanoid") })
                    FilterChip(selected = settings.pieceStyle == PieceRenderStyle.CLASSIC_ROYAL, onClick = { onUpdate { it.copy(pieceStyle = PieceRenderStyle.CLASSIC_ROYAL) } }, label = { Text("Classic Royal") })
                }
                Text("Camera Sensitivity: ${"%.1f".format(settings.cameraSensitivity)}x")
                Slider(value = settings.cameraSensitivity, onValueChange = { v -> onUpdate { it.copy(cameraSensitivity = v) } }, valueRange = 0.5f..2.0f)
                Text("Walk Animation Speed: ${"%.1f".format(settings.animationSpeed)}x")
                Slider(value = settings.animationSpeed, onValueChange = { v -> onUpdate { it.copy(animationSpeed = v) } }, valueRange = 0.5f..2.0f)
            }

            SectionCard(if (hi) "गेमप्ले व एक्सेसिबिलिटी" else "Gameplay & Accessibility") {
                SwitchRow(if (hi) "वैध चालें दिखाएँ" else "Show Legal Move Dots", settings.showLegalMoves) { v -> onUpdate { it.copy(showLegalMoves = v) } }
                SwitchRow(if (hi) "A–H / 1–8 निर्देशांक दिखाएँ" else "Show Board Coordinates", settings.showCoordinates) { v -> onUpdate { it.copy(showCoordinates = v) } }
                SwitchRow(if (hi) "बाएँ हाथ का नियंत्रण" else "Left-Handed Controls", settings.leftHandedControls) { v -> onUpdate { it.copy(leftHandedControls = v) } }
                SwitchRow(if (hi) "बैटरी सेविंग मोड" else "Battery-Saving Mode", settings.batterySavingMode) { v -> onUpdate { it.copy(batterySavingMode = v) } }
                SwitchRow(if (hi) "हाई-कॉन्ट्रास्ट एक्सेसिबिलिटी" else "High-Contrast Mode", settings.highContrastMode) { v -> onUpdate { it.copy(highContrastMode = v) } }
                SwitchRow(if (hi) "पैरेंटल नियंत्रण जानकारी लॉक" else "Parental Gate Notice", settings.parentalLockEnabled) { v -> onUpdate { it.copy(parentalLockEnabled = v) } }
            }

            Button(onClick = onOpenPrivacyAbout, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Rounded.Policy, null)
                Text("  " + if (hi) "गोपनीयता नीति, पैरेंटल जानकारी व मदद" else "Privacy Policy, Parental Info & About")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAboutScreen(settings: GameSettings, onBack: () -> Unit) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "गोपनीयता और परिचय" else "Privacy, Safety & About", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard("Ultimate 3D Chess World (v1.0)") {
                Text("Package: com.aistudio.chessworld.vkzrpn", color = HoloCyan, style = MaterialTheme.typography.labelSmall)
                Text("All core gameplay, chess AI, academy lessons, puzzles, match history, and supplied audio SFX work 100% offline with zero login required.")
            }
            SectionCard("Child Safety & Google Play Families Policy") {
                Text("• Kids Mode disables App Open & Interstitial ads, sets tagForChildDirectedTreatment=TRUE, and disables personalized advertising (npa=1).")
                Text("• No unrestricted public chat or direct messaging between strangers is provided.")
                Text("• Rewarded ads are strictly optional and never grant rewards unless the SDK reward callback completes.")
                Text("• Zero loot boxes, gambling mechanics, or deceptive buttons.")
            }
            SectionCard("Data Collection & Privacy Policy") {
                Text("• Guest profiles, match history, lesson progress, and puzzle progress are stored locally on your device using Android Room & DataStore.")
                Text("• Optional Google Mobile Ads uses test ad unit IDs during development; replace and verify production IDs in the AdMob console prior to publishing.")
                Text("• See PRIVACY_POLICY.md in the project repository for the full template.")
            }
            SectionCard("Help & Support") {
                Text("Tap a piece to view all legal destinations, then tap a highlighted square to watch your holographic warrior walk or leap across the courtyard! Drag anywhere on the board to orbit the 3D camera.")
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
