package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.Track
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class ExternalMusicService(
    val displayName: String,
    val packageName: String,
    val honestyNote: String
) {
    SPOTIFY(
        displayName = "Spotify",
        packageName = "com.spotify.music",
        honestyNote = "Opens official Spotify app/web. Full in-app playback requires Spotify Premium & App Remote SDK approval."
    ),
    APPLE_MUSIC(
        displayName = "Apple Music",
        packageName = "com.apple.android.music",
        honestyNote = "Opens official Apple Music link. Full catalog playback requires MusicKit developer token & active subscription."
    ),
    YOUTUBE_MUSIC(
        displayName = "YouTube Music",
        packageName = "com.google.android.apps.youtube.music",
        honestyNote = "Opens official YouTube Music search/track page. Background/full streaming is handled inside the official app."
    )
}

object ExternalServiceLauncher {

    fun isInstalled(context: Context, service: ExternalMusicService): Boolean {
        return try {
            context.packageManager.getPackageInfo(service.packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openTrack(context: Context, service: ExternalMusicService, track: Track) {
        val query = "${track.title} ${track.artist}".trim()
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val targetUrl = when (service) {
            ExternalMusicService.SPOTIFY -> "https://open.spotify.com/search/$encoded"
            ExternalMusicService.APPLE_MUSIC -> {
                if (track.externalUrl.startsWith("https://music.apple.com")) {
                    track.externalUrl
                } else {
                    "https://music.apple.com/us/search?term=$encoded"
                }
            }
            ExternalMusicService.YOUTUBE_MUSIC -> "https://music.youtube.com/search?q=$encoded"
        }
        launchUrl(context, targetUrl, service.displayName)
    }

    fun openServiceHome(context: Context, service: ExternalMusicService) {
        val url = when (service) {
            ExternalMusicService.SPOTIFY -> "https://open.spotify.com/"
            ExternalMusicService.APPLE_MUSIC -> "https://music.apple.com/"
            ExternalMusicService.YOUTUBE_MUSIC -> "https://music.youtube.com/"
        }
        launchUrl(context, url, service.displayName)
    }

    fun openMusicVideo(context: Context, track: Track) {
        val query = "${track.title} ${track.artist} official music video".trim()
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        launchUrl(context, "https://www.youtube.com/results?search_query=$encoded", "YouTube")
    }

    private fun launchUrl(context: Context, url: String, label: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open $label on this device.", Toast.LENGTH_SHORT).show()
        }
    }
}
