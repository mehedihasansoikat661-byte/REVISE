package com.revise.app.data.sync

import android.util.Base64
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.data.local.entity.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Per-account Firestore sync. Each Room row is stored as its own document so
 * the Firestore 1 MiB single-document limit does not cap the user's full history.
 */
object CloudSyncManager {
    private const val COLLECTION = "records"
    private const val BATCH_SIZE = 400

    private data class Row(val table: String, val key: String, val payload: String) {
        val documentId: String
            get() = table + "_" + Base64.encodeToString(
                key.toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
    }

    private fun records(database: AppDatabase): List<Row> {
        error("Use snapshot(database); this method is intentionally not called.")
    }

    private suspend fun snapshot(database: AppDatabase): List<Row> = withContext(Dispatchers.IO) {
        buildList {
            database.studyTimeDao().backupRows().forEach {
                add(Row("study_time", it.date, JSONObject().put("date", it.date).put("hours", it.hours).put("minutes", it.minutes).toString()))
            }
            database.studyTargetDao().backupRows().forEach {
                add(Row("study_target", it.targetDate, JSONObject().put("targetDate", it.targetDate).put("hours", it.hours).put("minutes", it.minutes).toString()))
            }
            database.studySubjectDao().backupRows().forEach {
                add(Row("study_subject", it.subject, JSONObject().put("subject", it.subject).put("completed", it.completed).toString()))
            }
            database.intellectualDao().backupSkills().forEach {
                add(Row("skill", it.name, JSONObject().put("name", it.name).put("note", it.note).toString()))
            }
            database.intellectualDao().backupRoutines().forEach {
                add(Row("skill_routine", it.id.toString(), JSONObject().put("id", it.id).put("title", it.title).put("completed", it.completed).toString()))
            }
            database.intellectualDao().backupSkillTimes().forEach {
                add(Row("skill_time", it.id.toString(), JSONObject().put("id", it.id).put("date", it.date).put("skill", it.skill).put("hours", it.hours).put("minutes", it.minutes).toString()))
            }
            database.intellectualDao().backupBooks().forEach {
                add(Row("book", it.title, JSONObject().put("title", it.title).put("author", it.author).put("category", it.category).put("currentPage", it.currentPage).put("totalPages", it.totalPages).put("completed", it.completed).toString()))
            }
            database.spiritualDao().backupRows().forEach {
                val key = it.date + "|" + it.activity
                add(Row("spiritual", key, JSONObject().put("date", it.date).put("activity", it.activity).put("completed", it.completed).toString()))
            }
            database.selfCareDao().backupRows().forEach {
                val key = it.date + "|" + it.activity
                add(Row("self_care", key, JSONObject().put("date", it.date).put("activity", it.activity).put("completed", it.completed).toString()))
            }
        }
    }

    private fun userCollection(uid: String) =
        FirebaseFirestore.getInstance().collection("users").document(uid).collection(COLLECTION)

    /**
     * First sync is a merge: local rows are written first, then cloud rows are
     * restored. This avoids discarding either side's existing records on upgrade.
     */
    suspend fun syncOnStart(database: AppDatabase) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val collection = userCollection(user.uid)
        val local = snapshot(database)
        val remote = collection.get().await()
        if (remote.isEmpty) {
            if (local.isNotEmpty()) writeRows(collection, local, deleteMissing = false)
            return
        }

        if (local.isNotEmpty()) {
            val batchRows = local.map { it }
            writeRows(collection, batchRows, deleteMissing = false)
        }
        val merged = collection.get().await().documents.mapNotNull { doc ->
            val table = doc.getString("table") ?: return@mapNotNull null
            val payload = doc.getString("payload") ?: return@mapNotNull null
            Row(table, doc.id, payload)
        }
        restoreRows(database, merged)
    }

    /** Uploads the complete local snapshot and propagates deletions. */
    suspend fun uploadLatest(database: AppDatabase) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        writeRows(userCollection(user.uid), snapshot(database), deleteMissing = true)
    }

    private suspend fun writeRows(
        collection: com.google.firebase.firestore.CollectionReference,
        rows: List<Row>,
        deleteMissing: Boolean
    ) {
        val existing = collection.get().await().documents.associateBy { it.id }
        val wanted = rows.associateBy { it.documentId }
        val operations = mutableListOf<suspend (com.google.firebase.firestore.WriteBatch) -> Unit>()

        rows.forEach { row ->
            val oldPayload = existing[row.documentId]?.getString("payload")
            if (oldPayload != row.payload) {
                operations += { batch ->
                    batch.set(collection.document(row.documentId), mapOf("table" to row.table, "payload" to row.payload), SetOptions.merge())
                }
            }
        }
        if (deleteMissing) {
            existing.keys.filterNot { it in wanted }.forEach { id ->
                operations += { batch -> batch.delete(collection.document(id)) }
            }
        }

        operations.chunked(BATCH_SIZE).forEach { chunk ->
            val batch = FirebaseFirestore.getInstance().batch()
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
            when (row.table) {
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

        database.runInTransaction {
            kotlinx.coroutines.runBlocking {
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
}
