package com.joy.calendar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class Holiday(
    val month: Int,
    val day: Int,
    val title: String,
    val note: String = ""
)

data class DayNote(
    val id: String,
    val dateKey: String,
    val text: String
)

object CalendarStore {
    private const val PREF = "calendar_prefs"
    private const val KEY_NOTES = "notes_json"
    private const val KEY_PANJIKA_REMINDER = "panjika_reminder_on"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun isPanjikaReminderEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_PANJIKA_REMINDER, false)

    fun setPanjikaReminderEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_PANJIKA_REMINDER, enabled).apply()
    }

    // Fixed & 2026-2027 Bangladesh public holidays
    fun getHolidaysForMonth(year: Int, month: Int): List<Holiday> {
        val list = ArrayList<Holiday>()

        when (month) {
            2 -> list.add(Holiday(2, 21, "শহীদ দিবস ও আন্তর্জাতিক মাতৃভাষা দিবস"))
            3 -> list.add(Holiday(3, 26, "স্বাধীনতা ও জাতীয় দিবস"))
            4 -> list.add(Holiday(4, 14, "পহেলা বৈশাখ (বাংলা নববর্ষ)"))
            5 -> list.add(Holiday(5, 1, "মে দিবস"))
            8 -> list.add(Holiday(8, 5, "জুলাই গণ-অভ্যুত্থান দিবস"))
            12 -> {
                list.add(Holiday(12, 16, "বিজয় দিবস"))
                list.add(Holiday(12, 25, "বড়দিন (ক্রিসমাস)"))
            }
        }

        if (year == 2026) {
            when (month) {
                2 -> list.add(Holiday(2, 4, "শব-ই-বরাত", "চাঁদ দেখার ওপর নির্ভরশীল"))
                3 -> {
                    list.add(Holiday(3, 17, "শব-ই-কদর", "চাঁদ দেখার ওপর নির্ভরশীল"))
                    list.add(Holiday(3, 20, "জুমাতুল বিদা"))
                    list.add(Holiday(3, 21, "ঈদুল ফিতর (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                }
                5 -> {
                    list.add(Holiday(5, 1, "বুদ্ধ পূর্ণিমা"))
                    list.add(Holiday(5, 27, "ঈদুল আজহা (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                }
                6 -> list.add(Holiday(6, 26, "পবিত্র আশুরা (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                8 -> list.add(Holiday(8, 26, "ঈদ-ই-মিলাদুন্নবী (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                9 -> list.add(Holiday(9, 4, "জন্মাষ্টমী"))
                10 -> list.add(Holiday(10, 20, "বিজয়া দশমী (দুর্গাপূজা)"))
            }
        } else if (year == 2027) {
            when (month) {
                1 -> list.add(Holiday(1, 24, "শব-ই-বরাত (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                3 -> {
                    list.add(Holiday(3, 6, "শব-ই-কদর (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                    list.add(Holiday(3, 10, "ঈদুল ফিতর (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                }
                5 -> {
                    list.add(Holiday(5, 17, "ঈদুল আজহা (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                    list.add(Holiday(5, 20, "বুদ্ধ পূর্ণিমা"))
                }
                6 -> list.add(Holiday(6, 15, "পবিত্র আশুরা (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                8 -> {
                    list.add(Holiday(8, 15, "ঈদ-ই-মিলাদুন্নবী (সম্ভাব্য)", "চাঁদ দেখার ওপর নির্ভরশীল"))
                    list.add(Holiday(8, 25, "জন্মাষ্টমী"))
                }
                10 -> list.add(Holiday(10, 10, "বিজয়া দশমী (দুর্গাপূজা)"))
            }
        }
        return list.sortedBy { it.day }
    }

    // Hindu Puja & Major Festivals (2026 & 2027)
    fun getHinduFestivalsForMonth(year: Int, month: Int): List<Holiday> {
        val list = ArrayList<Holiday>()
        if (month == 1 && year != 2026 && year != 2027) {
            list.add(Holiday(1, 14, "পৌষ সংক্রান্তি / মকর সংক্রান্তি"))
        }
        if (month == 4) {
            list.add(Holiday(4, 13, "চৈত্র সংক্রান্তি"))
        }
        if (month == 9 && year != 2026 && year != 2027) {
            list.add(Holiday(9, 17, "বিশ্বকর্মা পূজা"))
        }

        if (year == 2026) {
            when (month) {
                1 -> {
                    list.add(Holiday(1, 14, "পৌষ সংক্রান্তি (মকর সংক্রান্তি)"))
                    list.add(Holiday(1, 23, "সরস্বতী পূজা (শ্রীপঞ্চমী)"))
                }
                2 -> list.add(Holiday(2, 15, "মহাশিবরাত্রি"))
                3 -> {
                    list.add(Holiday(3, 3, "দোলযাত্রা (গৌর পূর্ণিমা)"))
                    list.add(Holiday(3, 26, "বাসন্তী মহাষ্টমী ও রাম নবমী"))
                }
                4 -> list.add(Holiday(4, 19, "অক্ষয় তৃতীয়া"))
                7 -> {
                    list.add(Holiday(7, 16, "রথযাত্রা"))
                    list.add(Holiday(7, 24, "উল্টো রথযাত্রা"))
                    list.add(Holiday(7, 29, "গুরু পূর্ণিমা"))
                }
                8 -> list.add(Holiday(8, 28, "রাখী পূর্ণিমা / ঝুলন সমাপ্তি"))
                9 -> {
                    list.add(Holiday(9, 4, "শ্রীকৃষ্ণ জন্মাষ্টমী"))
                    list.add(Holiday(9, 17, "বিশ্বকর্মা পূজা"))
                }
                10 -> {
                    list.add(Holiday(10, 10, "মহালয়া (দেবীপক্ষ সূচনা)"))
                    list.add(Holiday(10, 16, "দুর্গাপূজা — মহাষষ্ঠী"))
                    list.add(Holiday(10, 17, "দুর্গাপূজা — মহাসপ্তমী"))
                    list.add(Holiday(10, 18, "দুর্গাপূজা — মহাষ্টমী"))
                    list.add(Holiday(10, 19, "দুর্গাপূজা — মহানবমী"))
                    list.add(Holiday(10, 20, "বিজয়া দশমী"))
                    list.add(Holiday(10, 25, "কোজাগরী লক্ষ্মীপূজা"))
                }
                11 -> {
                    list.add(Holiday(11, 8, "শ্যামা পূজা (কালীপূজা ও দীপাবলি)"))
                    list.add(Holiday(11, 11, "ভ্রাতৃদ্বিতীয়া (ভাইফোঁটা)"))
                    list.add(Holiday(11, 18, "জগদ্ধাত্রী পূজা (নবমী)"))
                    list.add(Holiday(11, 24, "রাসযাত্রা"))
                }
            }
        } else if (year == 2027) {
            when (month) {
                1 -> list.add(Holiday(1, 14, "পৌষ সংক্রান্তি (মকর সংক্রান্তি)"))
                2 -> list.add(Holiday(2, 11, "সরস্বতী পূজা (শ্রীপঞ্চমী)"))
                3 -> {
                    list.add(Holiday(3, 6, "মহাশিবরাত্রি"))
                    list.add(Holiday(3, 22, "দোলযাত্রা (গৌর পূর্ণিমা)"))
                }
                4 -> list.add(Holiday(4, 15, "বাসন্তী পূজা ও রাম নবমী"))
                5 -> list.add(Holiday(5, 9, "অক্ষয় তৃতীয়া"))
                7 -> {
                    list.add(Holiday(7, 5, "রথযাত্রা"))
                    list.add(Holiday(7, 13, "উল্টো রথযাত্রা"))
                    list.add(Holiday(7, 18, "গুরু পূর্ণিমা"))
                }
                8 -> {
                    list.add(Holiday(8, 17, "রাখী পূর্ণিমা"))
                    list.add(Holiday(8, 25, "শ্রীকৃষ্ণ জন্মাষ্টমী"))
                }
                9 -> {
                    list.add(Holiday(9, 17, "বিশ্বকর্মা পূজা"))
                    list.add(Holiday(9, 29, "মহালয়া (দেবীপক্ষ সূচনা)"))
                }
                10 -> {
                    list.add(Holiday(10, 6, "দুর্গাপূজা — মহাষষ্ঠী"))
                    list.add(Holiday(10, 7, "দুর্গাপূজা — মহাসপ্তমী"))
                    list.add(Holiday(10, 8, "দুর্গাপূজা — মহাষ্টমী"))
                    list.add(Holiday(10, 9, "দুর্গাপূজা — মহানবমী"))
                    list.add(Holiday(10, 10, "বিজয়া দশমী"))
                    list.add(Holiday(10, 14, "কোজাগরী লক্ষ্মীপূজা"))
                    list.add(Holiday(10, 29, "শ্যামা পূজা (কালীপূজা ও দীপাবলি)"))
                }
                11 -> {
                    list.add(Holiday(11, 1, "ভ্রাতৃদ্বিতীয়া (ভাইফোঁটা)"))
                    list.add(Holiday(11, 8, "জগদ্ধাত্রী পূজা (নবমী)"))
                    list.add(Holiday(11, 14, "রাসযাত্রা"))
                }
            }
        }
        return list.sortedBy { it.day }
    }

    fun holidaysOn(date: LocalDate): List<Holiday> =
        getHolidaysForMonth(date.year, date.monthValue).filter { it.day == date.dayOfMonth }

    fun hinduFestivalsOn(date: LocalDate): List<Holiday> =
        getHinduFestivalsForMonth(date.year, date.monthValue).filter { it.day == date.dayOfMonth }

    fun getAllNotes(ctx: Context): MutableList<DayNote> {
        val raw = prefs(ctx).getString(KEY_NOTES, "[]") ?: "[]"
        val list = ArrayList<DayNote>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    DayNote(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        dateKey = o.optString("dateKey", ""),
                        text = o.optString("text", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    private fun saveAllNotes(ctx: Context, list: List<DayNote>) {
        val arr = JSONArray()
        for (n in list) {
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("dateKey", n.dateKey)
                put("text", n.text)
            })
        }
        prefs(ctx).edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    fun notesForDate(ctx: Context, date: LocalDate): List<DayNote> {
        val key = date.toString()
        return getAllNotes(ctx).filter { it.dateKey == key }
    }

    fun noteDateKeysForMonth(ctx: Context, year: Int, month: Int): Set<Int> {
        val prefix = String.format("%04d-%02d-", year, month)
        return getAllNotes(ctx)
            .filter { it.dateKey.startsWith(prefix) }
            .mapNotNull { it.dateKey.substringAfterLast('-').toIntOrNull() }
            .toHashSet()
    }

    fun addNote(ctx: Context, date: LocalDate, text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        val all = getAllNotes(ctx)
        all.add(DayNote(UUID.randomUUID().toString(), date.toString(), t))
        saveAllNotes(ctx, all)
    }

    fun updateNote(ctx: Context, id: String, newText: String) {
        val all = getAllNotes(ctx)
        val idx = all.indexOfFirst { it.id == id }
        if (idx >= 0) {
            all[idx] = all[idx].copy(text = newText.trim())
            saveAllNotes(ctx, all)
        }
    }

    fun deleteNote(ctx: Context, id: String) {
        val all = getAllNotes(ctx)
        all.removeAll { it.id == id }
        saveAllNotes(ctx, all)
    }

    fun exportNotesJson(ctx: Context): String = prefs(ctx).getString(KEY_NOTES, "[]") ?: "[]"

    fun importNotesJson(ctx: Context, json: String): Int {
        val arr = JSONArray(json.trim())
        val all = getAllNotes(ctx)
        val ids = all.map { it.id }.toHashSet()
        var added = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.optString("id", UUID.randomUUID().toString())
            val dk = o.optString("dateKey", "")
            val tx = o.optString("text", "")
            if (dk.isNotEmpty() && tx.isNotEmpty() && !ids.contains(id)) {
                all.add(DayNote(id, dk, tx))
                ids.add(id)
                added++
            }
        }
        saveAllNotes(ctx, all)
        return added
    }
}
