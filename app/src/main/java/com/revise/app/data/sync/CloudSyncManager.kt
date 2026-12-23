package com.revise.app.data.sync

import android.util.Base64
import androidx.room.withTransaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.data.local.entity.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Per-account sync with persistent per-record change markers.
 * A tombstone remains in the changes collection after a record is deleted,
 * preventing an old copy from another device from resurrecting it.
 */
object CloudSyncManager {
    private const val RECORDS = "records"
    private const val CHANGES = "changes"
    private const val BATCH_SIZE = 400
    private val syncMutex = Mutex()

    private data class RecordKey(val table: String, val id: String) {
        val documentId: String
            get() = table + "_" + Base64.encodeToString(
                id.toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
        val changeDocumentId: String
            get() = Base64.encodeToString(
                (table + "|" + id).toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
    }

    private data class Row(val key: RecordKey, val payload: String)
    private data class Change(
        val key: RecordKey,
        val deleted: Boolean,
        val changedAt: Long
    )

    private fun userCollection(uid: String, name: String): CollectionReference =
        FirebaseFirestore.getInstance().collection("users").document(uid).collection(name)

    private suspend fun snapshot(database: AppDatabase): List<Row> = withContext(Dispatchers.IO) {
        buildList {
            database.studyTimeDao().backupRows().forEach {
                add(Row(RecordKey("study_time", it.date), JSONObject().put("date", it.date).put("hours", it.hours).put("minutes", it.minutes).toString()))
            }
            database.studyTargetDao().backupRows().forEach {
                add(Row(RecordKey("study_target", it.targetDate), JSONObject().put("targetDate", it.targetDate).put("hours", it.hours).put("minutes", it.minutes).toString()))
            }
            database.studySubjectDao().backupRows().forEach {
                add(Row(RecordKey("study_subject", it.subject), JSONObject().put("subject", it.subject).put("completed", it.completed).toString()))
            }
            database.intellectualDao().backupSkills().forEach {
                add(Row(RecordKey("skill", it.name), JSONObject().put("name", it.name).put("note", it.note).toString()))
            }
            database.intellectualDao().backupRoutines().forEach {
                add(Row(RecordKey("skill_routine", it.id.toString()), JSONObject().put("id", it.id).put("title", it.title).put("completed", it.completed).toString()))
            }
            database.intellectualDao().backupSkillTimes().forEach {
                add(Row(RecordKey("skill_time", it.id.toString()), JSONObject().put("id", it.id).put("date", it.date).put("skill", it.skill).put("hours", it.hours).put("minutes", it.minutes).toString()))
            }
            database.intellectualDao().backupBooks().forEach {
                add(Row(RecordKey("book", it.title), JSONObject().put("title", it.title).put("author", it.author).put("category", it.category).put("currentPage", it.currentPage).put("totalPages", it.totalPages).put("completed", it.completed).toString()))
            }
            database.spiritualDao().backupRows().forEach {
                add(Row(RecordKey("spiritual", it.date + "|" + it.activity), JSONObject().put("date", it.date).put("activity", it.activity).put("completed", it.completed).toString()))
            }
            database.selfCareDao().backupRows().forEach {
                add(Row(RecordKey("self_care", it.date + "|" + it.activity), JSONObject().put("date", it.date).put("activity", it.activity).put("completed", it.completed).toString()))
            }
        }
    }

    private fun decodeRecordKey(documentId: String, table: String, data: Map<String, Any>): RecordKey? {
        val explicitId = data["recordId"] as? String
        if (explicitId != null) return RecordKey(table, explicitId)
        return try {
            val encoded = documentId.substringAfter(table + "_")
            val id = String(Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
            RecordKey(table, id)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun sync(database: AppDatabase) = syncMutex.withLock {
        val user = FirebaseAuth.getInstance().currentUser ?: return@withLock
        val recordsCollection = userCollection(user.uid, RECORDS)
        val changesCollection = userCollection(user.uid, CHANGES)

        // Fetch cloud state first. The local snapshot is taken afterwards, inside
        // a Room transaction, so edits made during network reads are not lost.
        val remoteRecordDocs = recordsCollection.get().await().documents
        val remoteRows = remoteRecordDocs.mapNotNull { doc ->
            val table = doc.getString("table") ?: return@mapNotNull null
            val data = doc.data ?: return@mapNotNull null
            val key = decodeRecordKey(doc.id, table, data) ?: return@mapNotNull null
            val payload = doc.getString("payload") ?: return@mapNotNull null
            key to Row(key, payload)
        }.toMap()

        val remoteChanges = changesCollection.get().await().documents.mapNotNull { doc ->
            val table = doc.getString("table") ?: return@mapNotNull null
            val id = doc.getString("recordId") ?: return@mapNotNull null
            val key = RecordKey(table, id)
            key to Change(key, doc.getBoolean("deleted") ?: false, doc.getLong("changedAt") ?: 0L)
        }.toMap()

        val mergedState = database.withTransaction {
            val localRows = snapshot(database).associateBy { it.key }
            val localChanges = database.syncChangeDao().getAll().associate {
                RecordKey(it.tableName, it.recordId) to Change(
                    RecordKey(it.tableName, it.recordId), it.deleted, it.changedAt
                )
            }

            val allKeys = buildSet {
                addAll(localRows.keys)
                addAll(remoteRows.keys)
                addAll(localChanges.keys)
                addAll(remoteChanges.keys)
            }
            val mergedChanges = mutableListOf<Change>()
            val mergedRows = mutableListOf<Row>()

            allKeys.forEach { key ->
                val localChange = localChanges[key]
                val remoteChange = remoteChanges[key]
                val chosen = when {
                    localChange == null -> remoteChange
                    remoteChange == null -> localChange
                    localChange.changedAt > remoteChange.changedAt -> localChange
                    remoteChange.changedAt > localChange.changedAt -> remoteChange
                    localChange.deleted != remoteChange.deleted ->
                        if (localChange.deleted) localChange else remoteChange
                    else -> localChange
                }
                val state = chosen ?: Change(key, false, 0L)
                mergedChanges += state
                if (!state.deleted) {
                    val row = when {
                        localChange != null && state == localChange -> localRows[key] ?: remoteRows[key]
                        remoteChange != null && state == remoteChange -> remoteRows[key] ?: localRows[key]
                        else -> localRows[key] ?: remoteRows[key]
                    }
                    if (row != null) mergedRows += row
                }
            }

            restoreRows(database, mergedRows)
            database.syncChangeDao().clear()
            database.syncChangeDao().replaceAll(
                mergedChanges.map { SyncChangeEntity(it.key.table, it.key.id, it.deleted, it.changedAt) }
            )
            mergedRows to mergedChanges
        }

        publish(recordsCollection, changesCollection, mergedState.first, mergedState.second)
    }

    /** Merge local and cloud state before publishing; safe for normal startup and manual sync. */
    suspend fun syncOnStart(database: AppDatabase) = sync(database)

    /**
     * One-way incremental upload for the debounced local-data observer.
     * It never restores/clears Room tables, so a routine upload cannot overwrite
     * a user's edit made while Firestore is being read.
     */
    suspend fun uploadLatest(database: AppDatabase) = syncMutex.withLock {
        val user = FirebaseAuth.getInstance().currentUser ?: return@withLock
        val recordsCollection = userCollection(user.uid, RECORDS)
        val changesCollection = userCollection(user.uid, CHANGES)

        val localRows = snapshot(database).associateBy { it.key }
        val localMarkers = database.syncChangeDao().getAll().map {
            Change(RecordKey(it.tableName, it.recordId), it.deleted, it.changedAt)
        }
        val remoteMarkers = changesCollection.get().await().documents.mapNotNull { doc ->
            val table = doc.getString("table") ?: return@mapNotNull null
            val id = doc.getString("recordId") ?: return@mapNotNull null
            val key = RecordKey(table, id)
            key to Change(key, doc.getBoolean("deleted") ?: false, doc.getLong("changedAt") ?: 0L)
        }.toMap()

        val winners = localMarkers.filter { local ->
            val remote = remoteMarkers[local.key]
            when {
                remote == null -> true
                local.changedAt > remote.changedAt -> true
                local.changedAt < remote.changedAt -> false
                local.deleted != remote.deleted -> local.deleted
                else -> false
            } && (local.deleted || localRows.containsKey(local.key))
        }
        publish(recordsCollection, changesCollection, winners.mapNotNull { localRows[it.key] }, winners)
    }

    private suspend fun publish(
        records: CollectionReference,
        changes: CollectionReference,
        rows: List<Row>,
        markers: List<Change>
    ) {
        val firestore = FirebaseFirestore.getInstance()
        val rowByKey = rows.associateBy { it.key }
        val operations = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

        markers.forEach { marker ->
            val changeRef = changes.document(marker.key.changeDocumentId)
            operations += { batch ->
                batch.set(changeRef, mapOf(
                    "table" to marker.key.table,
                    "recordId" to marker.key.id,
                    "deleted" to marker.deleted,
                    "changedAt" to marker.changedAt
                ))
            }
            val recordRef = records.document(marker.key.documentId)
            if (marker.deleted) {
                operations += { batch -> batch.delete(recordRef) }
            } else {
                val row = rowByKey[marker.key]
                if (row != null) {
                    operations += { batch ->
                        batch.set(recordRef, mapOf(
                            "table" to marker.key.table,
                            "recordId" to marker.key.id,
                            "payload" to row.payload
                        ))
                    }
                }
            }
        }

        operations.chunked(BATCH_SIZE).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { it(batch) }
            batch.commit().await()
        }
    }

    private suspend fun restoreRows(database: AppDatabase, rows: List<Row>) = withContext(Dispatchers.IO) {
        val study = mutableListOf<StudyTimeEntity>()
        val targets = mutableListOf<StudyTargetEntity>()
        val subjects = mutableListOf<StudySubjectEntity>()
        val skills = mutableListOf<SkillEntity>()
        val routines = mutableListOf<SkillRoutineEntity>()
        val skillTimes = mutableListOf<SkillTimeEntity>()
        val books = mutableListOf<BookEntity>()
        val spiritual = mutableListOf<SpiritualRecordEntity>()
        val selfCare = mutableListOf<SelfCareRecordEntity>()

        rows.forEach { row ->
            val o = JSONObject(row.payload)
            when (row.key.table) {
                "study_time" -> study += StudyTimeEntity(o.getString("date"), o.getInt("hours"), o.getInt("minutes"))
                "study_target" -> targets += StudyTargetEntity(o.getString("targetDate"), o.getInt("hours"), o.getInt("minutes"))
                "study_subject" -> subjects += StudySubjectEntity(o.getString("subject"), o.getBoolean("completed"))
                "skill" -> skills += SkillEntity(o.getString("name"), o.optString("note"))
                "skill_routine" -> routines += SkillRoutineEntity(o.getLong("id"), o.getString("title"), o.getBoolean("completed"))
                "skill_time" -> skillTimes += SkillTimeEntity(o.getLong("id"), o.getString("date"), o.getString("skill"), o.getInt("hours"), o.getInt("minutes"))
                "book" -> books += BookEntity(o.getString("title"), o.optString("author"), o.getString("category"), o.getInt("currentPage"), o.getInt("totalPages"), o.getBoolean("completed"))
                "spiritual" -> spiritual += SpiritualRecordEntity(o.getString("date"), o.getString("activity"), o.getBoolean("completed"))
                "self_care" -> selfCare += SelfCareRecordEntity(o.getString("date"), o.getString("activity"), o.getBoolean("completed"))
            }
        }

        database.withTransaction {
            database.studyTimeDao().clearRows()
            database.studyTargetDao().clearRows()
            database.studySubjectDao().clearRows()
            database.intellectualDao().clearSkills()
            database.intellectualDao().clearRoutines()
            database.intellectualDao().clearSkillTimes()
            database.intellectualDao().clearBooks()
            database.spiritualDao().clearRows()
            database.selfCareDao().clearRows()

            database.studyTimeDao().restoreRows(study)
            database.studyTargetDao().restoreRows(targets)
            database.studySubjectDao().restoreRows(subjects)
            database.intellectualDao().restoreSkills(skills)
            database.intellectualDao().restoreRoutines(routines)
            database.intellectualDao().restoreSkillTimes(skillTimes)
            database.intellectualDao().restoreBooks(books)
            database.spiritualDao().restoreRows(spiritual)
            database.selfCareDao().restoreRows(selfCare)
        }
    }
}
