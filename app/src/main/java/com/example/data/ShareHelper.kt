package com.example.data

import android.content.Context
import android.content.Intent
import com.example.audio.EqCatalog
import com.example.audio.EqualizerSettings
import com.example.audio.PlayableTrack

object ShareHelper {
    fun shareTrack(context: Context, track: PlayableTrack, eqPresetName: String) {
        val text = buildString {
            append("Listening to \"${track.title}\" by ${track.artist} on ChromaPulse")
            if (track.album.isNotBlank()) append(" (${track.album})")
            append("\nEQ Profile: $eqPresetName")
            if (track.sourceUri.startsWith("http")) {
                append("\nStream: ${track.sourceUri}")
            }
            append("\n#ChromaPulse #PsychedelicAudio")
        }
        launchChooser(context, "Share track", text)
    }

    fun sharePlaylist(context: Context, item: PlaylistWithTracks) {
        val tracksList = item.tracks.mapIndexed { idx, t ->
            "${idx + 1}. ${t.title} — ${t.artist}"
        }.joinToString("\n")
        val text = buildString {
            append("Check out my ChromaPulse playlist: \"${item.playlist.name}\"")
            if (item.playlist.description.isNotBlank()) {
                append("\n${item.playlist.description}")
            }
            if (tracksList.isNotBlank()) {
                append("\n\n$tracksList")
            }
            append("\n\n#ChromaPulse #Playlist")
        }
        launchChooser(context, "Share playlist", text)
    }

    fun shareEqPreset(context: Context, settings: EqualizerSettings) {
        val bands = EqCatalog.bands.mapIndexed { i, b ->
            val db = settings.gainsDb.getOrElse(i) { 0f }
            val sign = if (db >= 0f) "+" else ""
            "${b.label}Hz: $sign${"%.1f".format(db)}dB"
        }.joinToString(" | ")
        val text = "My ChromaPulse EQ Preset: \"${settings.activePresetName}\"\n$bands\nBass Boost: ${settings.bassBoostPercent.toInt()}% • Space Reverb: ${settings.reverbPercent.toInt()}%"
        launchChooser(context, "Share EQ preset", text)
    }

    private fun launchChooser(context: Context, chooserTitle: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
