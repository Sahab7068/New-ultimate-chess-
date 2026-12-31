package com.example.chess.multiplayer

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlin.random.Random

data class RoomInvite(
    val roomCode: String,
    val modeLabel: String,
    val fen: String,
    val hostName: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

class MultiplayerManager(private val context: Context) {
    fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /** Generates a clean 6-character alphanumeric room code for private room sharing. */
    fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    fun shareInvite(invite: RoomInvite) {
        val text = buildString {
            appendLine("Join my Ultimate Funny 3D Chess World match!")
            appendLine("Mode: ${invite.modeLabel}")
            appendLine("Room Code: ${invite.roomCode}")
            appendLine("Host: ${invite.hostName}")
            appendLine("Position (FEN): ${invite.fen}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Chess Room Invite").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
