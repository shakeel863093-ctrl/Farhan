package com.example.player

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LocalAudioImporter {

    suspend fun importAudioUris(context: Context, uris: List<Uri>): List<Track> =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val results = mutableListOf<Track>()

            uris.forEach { uri ->
                try {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // Some providers do not grant persistable permissions; still attempt to read.
                }

                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, uri)
                    val displayName = queryDisplayName(appContext, uri)
                        ?.substringBeforeLast('.')
                        ?.replace('_', ' ')
                        ?.trim()
                        .orEmpty()
                    val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.takeIf { it.isNotBlank() }
                        ?: displayName.ifBlank { "Local Track" }
                    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.takeIf { it.isNotBlank() }
                        ?: "Local Library"
                    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        .orEmpty()
                    val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        ?.takeIf { it.isNotBlank() }
                        ?: "Local Audio"
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?: 0L

                    val embeddedArt = retriever.embeddedPicture
                    var savedArtPath = ""
                    var dominantColorHex = 0xFF3BE4FFL
                    if (embeddedArt != null && embeddedArt.isNotEmpty()) {
                        val bmp = BitmapFactory.decodeByteArray(embeddedArt, 0, embeddedArt.size)
                        if (bmp != null) {
                            dominantColorHex = ArtworkColorExtractor.extractVibrantHex(bmp)
                            val artFile = File(
                                appContext.filesDir,
                                "local_art_${uri.toString().hashCode().toUInt()}.jpg"
                            )
                            try {
                                FileOutputStream(artFile).use { out ->
                                    out.write(embeddedArt)
                                }
                                savedArtPath = Uri.fromFile(artFile).toString()
                            } catch (_: Exception) {}
                        }
                    }

                    val id = "local_${uri.toString().hashCode().toUInt()}"
                    results.add(
                        Track(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            artworkUrl = savedArtPath,
                            mediaUri = uri.toString(),
                            language = "Local",
                            genre = genre,
                            sourceType = TrackSource.LOCAL_FULL,
                            dominantColorHex = dominantColorHex
                        )
                    )
                } catch (_: Exception) {
                    // Fallback metadata if MediaMetadataRetriever fails on a specific file header
                    val name = queryDisplayName(appContext, uri)
                        ?.substringBeforeLast('.')
                        ?.trim()
                        ?: "Local Track"
                    results.add(
                        Track(
                            id = "local_${uri.toString().hashCode().toUInt()}",
                            title = name,
                            artist = "Local Library",
                            mediaUri = uri.toString(),
                            language = "Local",
                            genre = "Local Audio",
                            sourceType = TrackSource.LOCAL_FULL
                        )
                    )
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {}
                }
            }
            results
        }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
