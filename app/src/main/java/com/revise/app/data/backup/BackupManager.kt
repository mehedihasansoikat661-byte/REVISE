package com.revise.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.data.local.entity.*
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    private const val VERSION = 1

    suspend fun export(context: Context, database: AppDatabase, uri: Uri) {
        val raw = exportJson(database)
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(raw) }
            ?: error("Could not open backup file.")
    }

    suspend fun exportJson(database: AppDatabase): String {
        val root = JSONObject().put("app", "REVISE").put("version", VERSION)
        val study = JSONArray()
        database.studyTimeDao().backupRows().forEach { study.put(JSONObject().put("date",it.date).put("hours",it.hours).put("minutes",it.minutes)) }
        root.put("studyTime", study)
        val targets = JSONArray()
        database.studyTargetDao().backupRows().forEach { targets.put(JSONObject().put("targetDate",it.targetDate).put("hours",it.hours).put("minutes",it.minutes)) }
        root.put("studyTargets", targets)
        val subjects = JSONArray()
        database.studySubjectDao().backupRows().forEach { subjects.put(JSONObject().put("subject",it.subject).put("completed",it.completed)) }
        root.put("studySubjects", subjects)
        val dailyStudy = JSONArray()
        database.studySubjectDao().backupDailyEntries().forEach { dailyStudy.put(JSONObject().put("date", it.date).put("subject", it.subject).put("completed", it.completed)) }
        root.put("dailyStudyEntries", dailyStudy)
        val skills = JSONArray()
        database.intellectualDao().backupSkills().forEach { skills.put(JSONObject().put("name",it.name).put("note",it.note)) }
        root.put("skills", skills)
        val routines = JSONArray()
        database.intellectualDao().backupRoutines().forEach { routines.put(JSONObject().put("id",it.id).put("title",it.title).put("completed",it.completed)) }
        root.put("skillRoutines", routines)
        val dailySkills = JSONArray()
        database.intellectualDao().backupDailySkillEntries().forEach { dailySkills.put(JSONObject().put("date", it.date).put("skill", it.skill).put("completed", it.completed)) }
        root.put("dailySkillEntries", dailySkills)
        val skillTimes = JSONArray()
        database.intellectualDao().backupSkillTimes().forEach { skillTimes.put(JSONObject().put("id",it.id).put("date",it.date).put("skill",it.skill).put("hours",it.hours).put("minutes",it.minutes)) }
        root.put("skillTimes", skillTimes)
        val skillTargets = JSONArray()
        database.intellectualDao().backupSkillTimeTargets().forEach { skillTargets.put(JSONObject().put("targetDate", it.targetDate).put("skill", it.skill).put("hours", it.hours).put("minutes", it.minutes)) }
        root.put("skillTimeTargets", skillTargets)
        val permanentSkillTargets = JSONArray()
        database.intellectualDao().backupPermanentSkillTargets().forEach { permanentSkillTargets.put(JSONObject().put("skill", it.skill).put("hours", it.hours).put("minutes", it.minutes)) }
        root.put("permanentSkillTargets", permanentSkillTargets)
        val books = JSONArray()
        database.intellectualDao().backupBooks().forEach { books.put(JSONObject().put("title",it.title).put("author",it.author).put("category",it.category).put("currentPage",it.currentPage).put("totalPages",it.totalPages).put("completed",it.completed)) }
        root.put("books", books)
        val bookReadingEntries = JSONArray()
        database.intellectualDao().backupBookReadingEntries().forEach { bookReadingEntries.put(JSONObject().put("date", it.date).put("bookTitle", it.bookTitle).put("targetPages", it.targetPages).put("actualPages", it.actualPages)) }
        root.put("bookReadingEntries", bookReadingEntries)
        val spiritual = JSONArray()
        database.spiritualDao().backupRows().forEach { spiritual.put(JSONObject().put("date",it.date).put("activity",it.activity).put("completed",it.completed)) }
        root.put("spiritualRecords", spiritual)
        val selfCare = JSONArray()
        database.selfCareDao().backupRows().forEach { selfCare.put(JSONObject().put("date",it.date).put("activity",it.activity).put("completed",it.completed)) }
        root.put("selfCareRecords", selfCare)
        return root.toString()
    }

    suspend fun restore(context: Context, database: AppDatabase, uri: Uri) {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Could not read backup file.")
        restoreFromJson(database, raw)
    }

    suspend fun restoreFromJson(database: AppDatabase, raw: String) {
        val root = JSONObject(raw)
        require(root.optString("app") == "REVISE" && root.optInt("version") == VERSION) { "This is not a supported REVISE backup file." }
        val required = listOf("studyTime","studyTargets","studySubjects","skills","skillRoutines","skillTimes","books","spiritualRecords","selfCareRecords")
        required.forEach { require(root.has(it) && root.get(it) is JSONArray) { "Backup file is incomplete: $it" } }

        val study = root.getJSONArray("studyTime").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); StudyTimeEntity(o.getString("date"),o.getInt("hours"),o.getInt("minutes")) } }
        val targets = root.getJSONArray("studyTargets").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); StudyTargetEntity(o.getString("targetDate"),o.getInt("hours"),o.getInt("minutes")) } }
        val subjects = root.getJSONArray("studySubjects").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); StudySubjectEntity(o.getString("subject"),o.getBoolean("completed")) } }
        val dailyStudy = root.optJSONArray("dailyStudyEntries")?.let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); StudyDailyEntryEntity(o.getString("date"),o.getString("subject"),o.getBoolean("completed")) } } ?: emptyList()
        val dailySkills = root.optJSONArray("dailySkillEntries")?.let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SkillDailyEntryEntity(o.getString("date"),o.getString("skill"),o.getBoolean("completed")) } } ?: emptyList()
        val skills = root.getJSONArray("skills").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SkillEntity(o.getString("name"),o.getString("note")) } }
        val routines = root.getJSONArray("skillRoutines").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SkillRoutineEntity(o.getLong("id"),o.getString("title"),o.getBoolean("completed")) } }
        val skillTimes = root.getJSONArray("skillTimes").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SkillTimeEntity(o.getLong("id"),o.getString("date"),o.getString("skill"),o.getInt("hours"),o.getInt("minutes")) } }
        val skillTargets = root.optJSONArray("skillTimeTargets")?.let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SkillTimeTargetEntity(o.getString("targetDate"),o.getString("skill"),o.getInt("hours"),o.getInt("minutes")) } } ?: emptyList()
        val permanentSkillTargets = root.optJSONArray("permanentSkillTargets")?.let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SkillPermanentTargetEntity(o.getString("skill"),o.getInt("hours"),o.getInt("minutes")) } } ?: emptyList()
        val books = root.getJSONArray("books").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); BookEntity(o.getString("title"),o.getString("author"),o.getString("category"),o.getInt("currentPage"),o.getInt("totalPages"),o.getBoolean("completed")) } }
        val bookReadingEntries = root.optJSONArray("bookReadingEntries")?.let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); BookReadingEntryEntity(o.getString("date"),o.getString("bookTitle"),o.getInt("targetPages"),o.getInt("actualPages")) } } ?: emptyList()
        val spiritual = root.getJSONArray("spiritualRecords").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SpiritualRecordEntity(o.getString("date"),o.getString("activity"),o.getBoolean("completed")) } }
        val selfCare = root.getJSONArray("selfCareRecords").let { a -> (0 until a.length()).map { val o=a.getJSONObject(it); SelfCareRecordEntity(o.getString("date"),o.getString("activity"),o.getBoolean("completed")) } }

        database.withTransaction {
            database.studyTimeDao().clearRows(); database.studyTargetDao().clearRows(); database.studySubjectDao().clearRows(); database.studySubjectDao().clearDailyEntries()
            database.intellectualDao().clearSkills(); database.intellectualDao().clearRoutines(); database.intellectualDao().clearDailySkillEntries(); database.intellectualDao().clearSkillTimes(); database.intellectualDao().clearSkillTimeTargets(); database.intellectualDao().clearPermanentSkillTargets(); database.intellectualDao().clearBooks(); database.intellectualDao().clearBookReadingEntries()
            database.spiritualDao().clearRows(); database.selfCareDao().clearRows()
            database.studyTimeDao().restoreRows(study); database.studyTargetDao().restoreRows(targets); database.studySubjectDao().restoreRows(subjects); database.studySubjectDao().restoreDailyEntries(dailyStudy)
            database.intellectualDao().restoreSkills(skills); database.intellectualDao().restoreRoutines(routines); database.intellectualDao().restoreDailySkillEntries(dailySkills); database.intellectualDao().restoreSkillTimes(skillTimes); database.intellectualDao().restoreSkillTimeTargets(skillTargets); database.intellectualDao().restorePermanentSkillTargets(permanentSkillTargets); database.intellectualDao().restoreBooks(books); database.intellectualDao().restoreBookReadingEntries(bookReadingEntries)
            database.spiritualDao().restoreRows(spiritual); database.selfCareDao().restoreRows(selfCare)
        }
    }
}