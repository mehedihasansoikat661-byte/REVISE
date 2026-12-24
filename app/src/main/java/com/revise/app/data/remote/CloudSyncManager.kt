package com.revise.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.revise.app.data.backup.BackupManager
import com.revise.app.data.local.database.AppDatabase
import kotlinx.coroutines.tasks.await

object CloudSyncManager {
    private fun backupDocument(uid: String) =
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .collection("records")
            .document("backup")

    suspend fun syncNow(uid: String, database: AppDatabase) {
        require(uid.isNotBlank()) { "Sign in with Google before syncing." }
        val payload = BackupManager.exportJson(database)
        backupDocument(uid).set(
            mapOf(
                "app" to "REVISE",
                "version" to 1,
                "payload" to payload,
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun restoreFromCloud(uid: String, database: AppDatabase) {
        require(uid.isNotBlank()) { "Sign in with Google before restoring." }
        val snapshot = backupDocument(uid).get().await()
        require(snapshot.exists()) { "No REVISE cloud backup was found for this Google account." }
        require(snapshot.getString("app") == "REVISE") { "The cloud backup is not a valid REVISE backup." }
        val payload = snapshot.getString("payload")
            ?: error("The cloud backup is incomplete.")
        BackupManager.restoreFromJson(database, payload)
    }

    suspend fun restoreOrCreate(uid: String, database: AppDatabase) {
        require(uid.isNotBlank()) { "Sign in with Google before syncing." }
        val snapshot = backupDocument(uid).get().await()
        if (snapshot.exists()) {
            require(snapshot.getString("app") == "REVISE") { "The cloud backup is not a valid REVISE backup." }
            val payload = snapshot.getString("payload")
                ?: error("The cloud backup is incomplete.")
            BackupManager.restoreFromJson(database, payload)
        } else {
            syncNow(uid, database)
        }
    }
}
