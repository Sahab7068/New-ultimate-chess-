package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.data.ChessContentCatalog
import com.example.chess.data.GameSettings
import com.example.chess.data.PlayerProfileEntity
import com.example.chess.multiplayer.RoomInvite
import com.example.ui.GameModeType
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineHubScreen(
    settings: GameSettings,
    profile: PlayerProfileEntity,
    isOnline: Boolean,
    lastInvite: RoomInvite?,
    onBack: () -> Unit,
    onCreateInvite: (String) -> RoomInvite,
    onShareInvite: (RoomInvite) -> Unit,
    onOpenMode: (GameModeType) -> Unit,
    onLoadReplayPgn: (String) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    var joinCode by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "ऑनलाइन मल्टीप्लेयर" else "Online Multiplayer", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Honest connection status banner
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isOnline) EmeraldVictory.copy(alpha = 0.14f) else AmberWarning.copy(alpha = 0.16f)
                ),
                border = BorderStroke(1.dp, if (isOnline) EmeraldVictory else AmberWarning)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        null,
                        tint = if (isOnline) EmeraldVictory else AmberWarning
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isOnline) {
                                if (hi) "इंटरनेट उपलब्ध है • गेस्ट आईडी: ${profile.playerCode}" else "Network Connected • Guest ID: ${profile.playerCode}"
                            } else {
                                if (hi) "ऑफ़लाइन मोड • लाइव मैच के लिए इंटरनेट चाहिए" else "Offline • Internet required for live multiplayer"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (hi) "लाइव सर्वर सिंक के लिए README.md के अनुसार Firebase Firestore जोड़ें।"
                            else "Live server-validated rooms require connecting your Firebase Firestore backend (see README.md). No fake players are used.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (settings.kidsMode) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmeraldVictory.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, EmeraldVictory)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, null, tint = EmeraldVictory)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (hi) "किड्स मोड सुरक्षा: सार्वजनिक चैट और अजनबी संदेश बंद हैं।"
                            else "Child Safety Active: Unrestricted public chat and direct messaging are disabled.",
                            color = Color.White
                        )
                    }
                }
            }

            // Private Room / Play With Friends
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, null, tint = RoyalGold)
                        Spacer(Modifier.width(8.dp))
                        Text(if (hi) "प्राइवेट रूम व मित्र आमंत्रण" else "Private Room & Friend Invite", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onCreateInvite("Private Room") },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss)
                        ) { Text(if (hi) "रूम कोड बनाएँ" else "Create Room Code", fontWeight = FontWeight.Bold) }
                        if (lastInvite != null) {
                            OutlinedButton(onClick = { onShareInvite(lastInvite) }) {
                                Icon(Icons.Rounded.Share, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (hi) "शेयर करें" else "Share")
                            }
                        }
                    }
                    if (lastInvite != null) {
                        Text(
                            "Room Code: ${lastInvite.roomCode}  •  Host: ${lastInvite.hostName}",
                            color = HoloCyan,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(6) },
                        label = { Text(if (hi) "मित्र का 6-अक्षर रूम कोड" else "Enter 6-character Room Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = joinCode.length == 6,
                        onClick = { onOpenMode(GameModeType.TWO_PLAYER_LOCAL) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Group, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (hi) "स्थानीय पास-एंड-प्ले खोलें" else "Open Local Match Fallback")
                    }
                }
            }

            // Quick Match / Ranked / Casual / Spectator
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { onOpenMode(GameModeType.QUICK_MATCH) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (hi) "क्विक मैच" else "Quick Match")
                }
                OutlinedButton(onClick = { onOpenMode(GameModeType.RANKED) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Public, null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (hi) "रैंक्ड" else "Ranked")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onOpenMode(GameModeType.CASUAL) }, modifier = Modifier.weight(1f)) {
                    Text(if (hi) "कैज़ुअल मैच" else "Casual")
                }
                OutlinedButton(onClick = { onOpenMode(GameModeType.SPECTATOR) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Visibility, null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (hi) "स्पेक्टेटर" else "Spectator")
                }
            }

            // Classic Replays
            Text(if (hi) "प्रसिद्ध ग्रैंडमास्टर रीप्ले" else "Featured Classic Replays", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
            ChessContentCatalog.CLASSIC_REPLAYS.forEach { game ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(game.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${game.white} vs ${game.black} (${game.year})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onLoadReplayPgn(game.pgn) }) {
                            Icon(Icons.Rounded.History, "Replay", tint = HoloCyan)
                        }
                    }
                }
            }
        }
    }
}
