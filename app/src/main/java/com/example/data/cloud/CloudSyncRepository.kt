package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to use cloud sync.")
    }

    fun observeCloudPlaylists(uid: String): Flow<List<CloudPlaylist>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudPlaylist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudFavorites(uid: String): Flow<List<CloudFavorite>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudFavorite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun pushPlaylist(playlist: PlaylistSummary, trackIds: List<String>): Result<Unit> {
        val docId = sanitizeFirestoreId(playlist.id)
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/playlists/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("playlists").document(docId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            val safeName = playlist.name.trim().take(80).ifBlank { "Untitled Playlist" }
            val safeDesc = playlist.description.trim().take(300)
            val safeMood = playlist.mood.trim().take(40)
            val safeLang = playlist.language.trim().take(40)
            val safeTrackIds = trackIds.take(200)

            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "description" to safeDesc,
                        "mood" to safeMood,
                        "language" to safeLang,
                        "trackIds" to safeTrackIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "description" to safeDesc,
                        "mood" to safeMood,
                        "language" to safeLang,
                        "trackIds" to safeTrackIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudPlaylist(playlistId: String): Result<Unit> {
        val docId = sanitizeFirestoreId(playlistId)
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/playlists/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("playlists").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushFavorite(track: Track): Result<Unit> {
        val docId = sanitizeFirestoreId(track.id)
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/favorites/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("favorites").document(docId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            val safeTitle = track.title.trim().take(200).ifBlank { "Untitled" }
            val safeArtist = track.artist.trim().take(150).ifBlank { "Unknown Artist" }
            val safeAlbum = track.album.trim().take(200)
            val safeLang = track.language.trim().take(40)
            val safeArt = track.artworkUrl.trim().take(600)
            val safePreview = track.previewUrl.trim().take(600)
            val safeSource = track.sourceType.name

            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "title" to safeTitle,
                        "artist" to safeArtist,
                        "album" to safeAlbum,
                        "language" to safeLang,
                        "artworkUrl" to safeArt,
                        "previewUrl" to safePreview,
                        "sourceType" to safeSource,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "artist" to safeArtist,
                        "album" to safeAlbum,
                        "language" to safeLang,
                        "artworkUrl" to safeArt,
                        "previewUrl" to safePreview,
                        "sourceType" to safeSource,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(trackId: String): Result<Unit> {
        val docId = sanitizeFirestoreId(trackId)
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/favorites/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("favorites").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
