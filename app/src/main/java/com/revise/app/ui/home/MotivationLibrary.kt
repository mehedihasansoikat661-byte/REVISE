package com.revise.app.ui.home

import android.content.Context
import java.time.Duration

data class DailyMotivationItem(val id: String, val category: String, val message: String, val reference: String = "")

object MotivationLibrary {
    private const val PREFS = "revise_daily_motivation"
    private const val HISTORY_KEY = "shown_history"
    private const val RETENTION_DAYS = 90L

    private val english = listOf(
"Small steps create meaningful change",
"Consistency is stronger than occasional intensity",
"Your future is shaped by today's choices",
"A difficult beginning can lead to a strong finish",
"Progress grows when you keep showing up",
"Discipline carries you when motivation feels low",
"Every focused hour is an investment in yourself",
"Patience gives steady effort room to work",
"You become more capable through practice",
"A setback is a moment, not your identity",
"Your effort matters even when nobody sees it",
"Clarity comes from taking the next step",
"A better routine begins with one decision",
"Growth asks for courage and repetition",
"You can restart without judging yesterday",
"The person you are becoming is built daily"
    )
    private val englishEndings = listOf(
"even when the result is not visible yet.",
"one honest effort at a time.",
"without needing everyone's approval.",
"by choosing progress over perfection.",
"when you return after a difficult day.",
"through actions that match your priorities.",
"with patience, focus, and self-respect.",
"when you keep promises to yourself.",
"by learning instead of giving up.",
"and let today's work be enough."
    )
    private val bengali = listOf(
"ছোট পদক্ষেপও বড় পরিবর্তনের শুরু",
"নিয়মিত চেষ্টা একদিন শক্তিতে পরিণত হয়",
"আজকের সিদ্ধান্তই আগামী দিনের পথ তৈরি করে",
"কঠিন শুরু মানেই খারাপ পরিণতি নয়",
"প্রতিদিন ফিরে আসাটাই অগ্রগতির অংশ",
"অনুপ্রেরণা কম থাকলেও শৃঙ্খলা ধরে রাখো",
"নিজের জন্য দেওয়া সময় কখনো বৃথা যায় না",
"ধৈর্য থাকলে ধারাবাহিক পরিশ্রম ফল দেয়",
"অনুশীলন তোমাকে আগের চেয়ে দক্ষ করে",
"একটি ব্যর্থতা তোমার পরিচয় নয়",
"নীরব পরিশ্রমও মূল্যবান",
"পরের সঠিক পদক্ষেপ থেকেই স্পষ্টতা আসে",
"ভালো অভ্যাস শুরু হয় একটি সিদ্ধান্ত দিয়ে",
"উন্নতির জন্য সাহস ও পুনরাবৃত্তি দরকার",
"গতকাল খারাপ গেলেও আজ আবার শুরু করা যায়",
"তুমি যে মানুষ হতে চাও, তাকে প্রতিদিন গড়ে তুলতে হয়"
    )
    private val bengaliEndings = listOf(
"ফল দেরিতে এলেও চেষ্টা থামিও না।",
"একবারে সব নয়, আজকের কাজটুকু শেষ করো।",
"অন্যের সঙ্গে নয়, নিজের গতকালের সঙ্গে তুলনা করো।",
"ভুল হলে শিক্ষা নাও, নিজেকে ছোট করো না।",
"মন না চাইলেও ছোট একটি কাজ শুরু করো।",
"নিজের প্রতিশ্রুতিকে গুরুত্ব দাও।",
"সময়কে কাজে লাগাও, নিখুঁত সময়ের অপেক্ষা কোরো না।",
"ধৈর্য ধরে একই পথে এগিয়ে চলো।",
"অল্প অগ্রগতিকে অবহেলা কোরো না।",
"নিজের প্রতি সম্মান রেখে আবার চেষ্টা করো।"
    )
    private val tips = listOf(
"আজকের সবচেয়ে গুরুত্বপূর্ণ কাজটি লিখে রাখো",
"পড়তে বসার আগে প্রয়োজনীয় বই ও খাতা গুছিয়ে নাও",
"কাজকে ছোট ছোট ধাপে ভাগ করো",
"একটি নির্দিষ্ট সময়সীমা ঠিক করো",
"ফোনের অপ্রয়োজনীয় নোটিফিকেশন বন্ধ রাখো",
"কাজ শুরুর আগে দুই মিনিট পরিকল্পনা করো",
"দিন শেষে নিজের অগ্রগতি লিখে রাখো",
"কঠিন বিষয়টি সতেজ সময়ে অনুশীলন করো",
"একসঙ্গে অনেক কাজ না করে একটিতে মন দাও",
"পরের দিনের লক্ষ্য আগের রাতে ঠিক করো",
"বিরতির সময় নির্ধারণ করে কাজে ফিরো",
"অসমাপ্ত কাজের পরের ধাপটি লিখে রাখো",
"আজ একটি দুর্বল জায়গায় অনুশীলন করো",
"কাজের পরিবেশ থেকে একটি বিভ্রান্তি সরাও",
"নিজের লক্ষ্যকে বাস্তবসম্মত পরিমাণে ভাগ করো",
"দিনের শেষে একটি ভালো সিদ্ধান্ত চিহ্নিত করো"
    )
    private val tipEndings = listOf(
"এবং সেটি শেষ না হওয়া পর্যন্ত অপ্রয়োজনীয় কাজে যেও না।",
"যাতে শুরু করতে সময় নষ্ট না হয়।",
"তারপর প্রথম ধাপটি এখনই সম্পন্ন করো।",
"এতে কাজটি পরিমাপ করা সহজ হবে।",
"একটি কাজ শেষ হলে পরেরটিতে যাও।",
"লক্ষ্য পূরণ হলে ছোট বিরতি নাও।",
"যা হয়নি, তার কারণ লিখে সমাধান ঠিক করো।",
"প্রতিদিন একই সময়ে করার চেষ্টা করো।",
"প্রয়োজনে লক্ষ্য ছোট করো, কিন্তু বাদ দিও না।",
"নিজের বাস্তব সময় ও শক্তির হিসাব রাখো।"
    )
    private val verses = listOf(
        "নিশ্চয়ই কষ্টের সাথে স্বস্তি রয়েছে।" to "সূরা আশ-শারহ ৯৪:৫–৬",
        "আল্লাহ কাউকে তার সাধ্যের বাইরে দায়িত্ব দেন না।" to "সূরা আল-বাকারা ২:২৮৬",
        "আল্লাহর স্মরণেই অন্তর প্রশান্ত হয়।" to "সূরা আর-রা‘দ ১৩:২৮",
        "যে আল্লাহর ওপর ভরসা করে, তাঁর জন্য আল্লাহই যথেষ্ট।" to "সূরা আত-তালাক ৬৫:৩",
        "নিশ্চয়ই আল্লাহ ধৈর্যশীলদের সঙ্গে আছেন।" to "সূরা আল-বাকারা ২:১৫৩",
        "মানুষের জন্য তাই রয়েছে, যার জন্য সে চেষ্টা করে।" to "সূরা আন-নাজম ৫৩:৩৯",
        "তোমরা আল্লাহর রহমত থেকে নিরাশ হয়ো না।" to "সূরা আয-যুমার ৩৯:৫৩",
        "আল্লাহ সৎকর্মশীলদের প্রতিদান নষ্ট করেন না।" to "সূরা আত-তাওবা ৯:১২০",
        "যে অণু পরিমাণ ভালো কাজ করবে, সে তা দেখতে পাবে।" to "সূরা আয-যিলযাল ৯৯:৭",
        "আর যে অণু পরিমাণ মন্দ কাজ করবে, সে তা দেখতে পাবে।" to "সূরা আয-যিলযাল ৯৯:৮",
        "নিশ্চয়ই আল্লাহ ধৈর্যশীলদের ভালোবাসেন।" to "সূরা আলে ইমরান ৩:১৪৬",
        "তোমরা কৃতজ্ঞ হলে আমি অবশ্যই তোমাদের আরও বাড়িয়ে দেব।" to "সূরা ইবরাহিম ১৪:৭",
        "আল্লাহর রহমত থেকে নিরাশ হয়ো না।" to "সূরা ইউসুফ ১২:৮৭",
        "আল্লাহর ওপর ভরসা করো; তিনিই কর্মবিধায়ক হিসেবে যথেষ্ট।" to "সূরা আল-আহযাব ৩৩:৩",
        "আল্লাহ কোনো জাতির অবস্থা পরিবর্তন করেন না, যতক্ষণ না তারা নিজেদের পরিবর্তন করে।" to "সূরা আর-রা‘দ ১৩:১১",
        "তোমরা ধৈর্য ও সালাতের মাধ্যমে সাহায্য প্রার্থনা করো।" to "সূরা আল-বাকারা ২:৪৫",
        "আল্লাহ সৎকর্মশীলদের সঙ্গে আছেন।" to "সূরা আল-আনকাবুত ২৯:৬৯",
        "তোমরা ভালো কাজ ও তাকওয়ার কাজে পরস্পর সহযোগিতা করো।" to "সূরা আল-মায়িদা ৫:২",
        "নিশ্চয়ই আল্লাহর প্রতিশ্রুতি সত্য।" to "সূরা আর-রূম ৩০:৬০",
        "তোমরা আল্লাহর অনুগ্রহের কথা স্মরণ করো।" to "সূরা আল-বাকারা ২:২৩১"
    )

    val all: List<DailyMotivationItem> = buildList {
        english.forEachIndexed { i, lead ->
            englishEndings.forEachIndexed { j, ending ->
                add(DailyMotivationItem("EN_${i}_${j}", "ENGLISH QUOTE", "$lead, $ending"))
            }
        }
        bengali.forEachIndexed { i, lead ->
            bengaliEndings.forEachIndexed { j, ending ->
                add(DailyMotivationItem("BN_${i}_${j}", "BENGALI QUOTE", "$lead — $ending"))
            }
        }
        tips.forEachIndexed { i, lead ->
            tipEndings.forEachIndexed { j, ending ->
                add(DailyMotivationItem("TIP_${i}_${j}", "MOTIVATIONAL TIP", "$lead, $ending"))
            }
        }
        verses.forEachIndexed { index, verse ->
            add(DailyMotivationItem("QURAN_${index}", "QURANIC VERSE", verse.first, verse.second))
        }
    }

    fun next(context: Context): DailyMotivationItem {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val cutoff = now - Duration.ofDays(RETENTION_DAYS).toMillis()
        val history = prefs.getString(HISTORY_KEY, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('|')
                if (parts.size != 2) null else parts[0] to parts[1].toLongOrNull()
            }
            .filter { it.second != null && it.second!! >= cutoff }
        val recentIds = history.map { it.first }.toSet()
        val candidates = all.filterNot { it.id in recentIds }
        val selected = (candidates.ifEmpty { all }).random()
        val updatedHistory = (history + (selected.id to now))
            .distinctBy { it.first }
            .joinToString("\n") { "${it.first}|${it.second}" }
        prefs.edit().putString(HISTORY_KEY, updatedHistory).apply()
        return selected
    }
}
