package com.adam.storageorganizer.data

import com.adam.storageorganizer.core.SL
import com.adam.storageorganizer.utils.getBarcode
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class BulkUpsertRow(
    val name: String,       // required
    val status: String?,    // optional; defaults to "in_storage"
)


const val CHUNK_SIZE = 4 * SL.FIREBASE_CHUNK_LIMIT

class GamesRepository {

    private fun col() = SL.db.collection("users")
        .document(SL.auth.currentUser?.uid ?: error("Not signed in"))
        .collection("games")

    suspend fun listOnce(): List<Game> =
        col().orderBy("name").get().await().toObjects(Game::class.java)

    fun observeList() = callbackFlow {
        val reg = col().orderBy("name").addSnapshotListener { snap, e ->
            if (e != null) {
                close(e); return@addSnapshotListener
            }
            trySend(snap?.toObjects(Game::class.java).orEmpty())
        }
        awaitClose { reg.remove() }
    }

    /** Creates a new game and returns the new document id */
    suspend fun add(name: String, status: String, barcode: String): String {
        val ref = col().document()
        val data = mapOf(
            "id" to ref.id,
            "name" to name,
            "status" to status,
            "barcode" to barcode,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(data).await()
        return ref.id
    }

    fun observe(gameId: String): Flow<Game?> = callbackFlow {
        val docRef = col().document(gameId)
        val reg: ListenerRegistration = docRef.addSnapshotListener { snap, e ->
            if (e != null) {
                close(e); return@addSnapshotListener
            }
            trySend(snap?.toObject(Game::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun get(gameId: String): Game? =
        col().document(gameId).get().await().toObject(Game::class.java)

    suspend fun update(gameId: String, updates: Map<String, Any?>) {
        col().document(gameId)
            .update(updates + ("updatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    suspend fun searchByName(query: String): List<Game> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        return col()
            .orderBy("name") // make sure there's an index on "name"
            .whereGreaterThanOrEqualTo("name", q)
            .whereLessThan("name", q + '\uf8ff')
            .limit(50)
            .get().await()
            .toObjects(Game::class.java)
    }

    suspend fun findByBarcode(barcode: String): Game? =
        col().whereEqualTo("barcode", barcode.trim())
            .limit(1)
            .get().await()
            .toObjects(Game::class.java)
            .firstOrNull()

    suspend fun upsertBatch(rows: List<BulkUpsertRow>): Int {
        var processed = 0
        for (chunk in rows.chunked(SL.FIREBASE_CHUNK_LIMIT)) {
            val batch = SL.db.batch()
            chunk.forEach { r ->
                val docRef = col().document()
                val finalId = docRef.id
                val data = mapOf(
                    "id" to finalId,
                    "name" to r.name,
                    "status" to (r.status?.ifBlank { null } ?: "in_storage"),
                    "barcode" to getBarcode(r.name),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, data, SetOptions.merge())
            }
            batch.commit().await()
            processed += chunk.size
        }
        return processed
    }
}
