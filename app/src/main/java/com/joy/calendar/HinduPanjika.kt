package com.joy.calendar

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

data class PanjikaInfo(
    val paksha: String,
    val tithiName: String,
    val tithiNumber: Int,
    val isEkadashi: Boolean,
    val isPurnima: Boolean,
    val isAmavasya: Boolean,
    val badge: String
) {
    val summary: String
        get() = "$paksha • $tithiName" + if (badge.isNotEmpty()) " $badge" else ""
}

object HinduPanjika {

    private val TITHI_NAMES = arrayOf(
        "প্রতিপদ", "দ্বিতীয়া", "তৃতীয়া", "চতুর্থী", "পঞ্চমী",
        "ষষ্ঠী", "সপ্তমী", "অষ্টমী", "নবমী", "দশমী",
        "একাদশী", "দ্বাদশী", "ত্রয়োদশী", "চতুর্দশী", "পূর্ণিমা",
        "প্রতিপদ", "দ্বিতীয়া", "তৃতীয়া", "চতুর্থী", "পঞ্চমী",
        "ষষ্ঠী", "সপ্তমী", "অষ্টমী", "নবমী", "দশমী",
        "একাদশী", "দ্বাদশী", "ত্রয়োদশী", "চতুর্দশী", "অমাবস্যা"
    )

    private fun norm360(deg: Double): Double {
        var d = deg % 360.0
        if (d < 0) d += 360.0
        return d
    }

    private fun rad(deg: Double): Double = deg * PI / 180.0

    // Julian Day at 00:00 UTC (= 06:00 AM Bangladesh Time, sunrise tithi)
    private fun julianDayAtSunriseBST(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    fun forDate(date: LocalDate): PanjikaInfo {
        val jd = julianDayAtSunriseBST(date.year, date.monthValue, date.dayOfMonth)
        val d = jd - 2451545.0

        // Sun ecliptic longitude
        val gSun = norm360(357.529 + 0.98560028 * d)
        val qSun = norm360(280.459 + 0.98564736 * d)
        val sunLon = norm360(qSun + 1.915 * sin(rad(gSun)) + 0.020 * sin(rad(2.0 * gSun)))

        // Moon ecliptic longitude (with major perturbations)
        val lMoon = norm360(218.316 + 13.176396 * d)
        val mMoon = norm360(134.963 + 13.064993 * d)
        val fMoon = norm360(93.272 + 13.229350 * d)
        val elongMean = norm360(lMoon - qSun)

        val moonLon = norm360(
            lMoon +
                6.289 * sin(rad(mMoon)) +
                1.274 * sin(rad(2.0 * elongMean - mMoon)) +
                0.658 * sin(rad(2.0 * elongMean)) +
                0.214 * sin(rad(2.0 * mMoon)) -
                0.186 * sin(rad(gSun)) -
                0.114 * sin(rad(2.0 * fMoon))
        )

        val elongation = norm360(moonLon - sunLon)
        val idx = floor(elongation / 12.0).toInt().coerceIn(0, 29)

        val paksha = if (idx < 15) "শুক্লপক্ষ" else "কৃষ্ণপক্ষ"
        val tithiNum = (idx % 15) + 1
        val tithiName = TITHI_NAMES[idx]
        val isEkadashi = (tithiNum == 11)
        val isPurnima = (idx == 14)
        val isAmavasya = (idx == 29)
        val badge = when {
            isPurnima -> "🌕"
            isAmavasya -> "🌑"
            isEkadashi -> "🙏"
            else -> ""
        }
        return PanjikaInfo(
            paksha = paksha,
            tithiName = tithiName,
            tithiNumber = tithiNum,
            isEkadashi = isEkadashi,
            isPurnima = isPurnima,
            isAmavasya = isAmavasya,
            badge = badge
        )
    }
}
