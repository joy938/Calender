package com.joy.calendar

import java.time.LocalDate
import java.time.Year
import java.time.temporal.ChronoUnit

data class BanglaDate(
    val day: Int,
    val monthIdx: Int,
    val monthName: String,
    val year: Int,
    val season: String
)

object BanglaCalendar {

    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    val BN_MONTHS = arrayOf(
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"
    )

    val EN_MONTHS_BN = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val SEASONS = arrayOf("গ্রীষ্ম", "বর্ষা", "শরৎ", "হেমন্ত", "শীত", "বসন্ত")

    fun toBanglaDigits(num: Int): String = toBanglaDigits(num.toString())

    fun toBanglaDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) {
            if (c in '0'..'9') sb.append(BN_DIGITS[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    fun fromGregorian(date: LocalDate): BanglaDate {
        val boishakhStartThisYear = LocalDate.of(date.year, 4, 14)
        val startYear = if (date.isBefore(boishakhStartThisYear)) date.year - 1 else date.year
        val bnStartDate = LocalDate.of(startYear, 4, 14)
        val bnYear = startYear - 593

        val nextGregorianYear = startYear + 1
        val falgunDays = if (Year.isLeap(nextGregorianYear.toLong())) 30 else 29

        val monthLengths = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, falgunDays, 30)
        var offset = ChronoUnit.DAYS.between(bnStartDate, date).toInt()

        var mIdx = 0
        while (mIdx < 11 && offset >= monthLengths[mIdx]) {
            offset -= monthLengths[mIdx]
            mIdx++
        }
        val bnDay = offset + 1
        val season = SEASONS[mIdx / 2]

        return BanglaDate(
            day = bnDay,
            monthIdx = mIdx,
            monthName = BN_MONTHS[mIdx],
            year = bnYear,
            season = season
        )
    }
}
