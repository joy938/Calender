package com.joy.calendar

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

class MainActivity : Activity() {

    private lateinit var tabButtons: List<Button>
    private lateinit var calPanel: LinearLayout
    private lateinit var diffPanel: LinearLayout

    // Calendar views
    private lateinit var tvMonthTitle: TextView
    private lateinit var tvBanglaMonthHeader: TextView
    private lateinit var gridContainer: LinearLayout
    private lateinit var tvSelectedHeader: TextView
    private lateinit var tvSelectedBangla: TextView
    private lateinit var tvSelectedTithi: TextView
    private lateinit var selectedDetailsContainer: LinearLayout
    private lateinit var monthPanjikaContainer: LinearLayout
    private lateinit var monthHolidayContainer: LinearLayout
    private lateinit var btnPanjikaReminder: Button

    // Date diff views
    private lateinit var btnDate1: Button
    private lateinit var btnDate2: Button
    private lateinit var tvDiffResult: TextView

    private var activeTab = 0
    private var currentMonthDate: LocalDate = LocalDate.now().withDayOfMonth(1)
    private var selectedDate: LocalDate = LocalDate.now()
    private var diffDate1: LocalDate = LocalDate.now()
    private var diffDate2: LocalDate = LocalDate.now().plusDays(30)

    private var isLightTheme = false
    private fun cPage() = if (isLightTheme) "#F8FAFC" else "#0B1320"
    private fun cCard() = if (isLightTheme) "#FFFFFF" else "#131E30"
    private fun cCell() = if (isLightTheme) "#F1F5F9" else "#0F172A"
    private fun cStroke() = if (isLightTheme) "#CBD5E1" else "#24324A"
    private fun cText() = if (isLightTheme) "#0F172A" else "#F8FAFC"
    private fun cSubText() = if (isLightTheme) "#475569" else "#94A3B8"
    private fun cMuted() = if (isLightTheme) "#64748B" else "#64748B"
    private fun cAccentBn() = if (isLightTheme) "#0284C7" else "#38BDF8"
    private fun cAccentGreen() = if (isLightTheme) "#059669" else "#34D399"
    private fun cAccentPuja() = if (isLightTheme) "#B45309" else "#FBBF24"
    private fun cPujaBg() = if (isLightTheme) "#FEF3C7" else "#2E1A05"
    private fun cHolBg() = if (isLightTheme) "#FEE2E2" else "#450A0A"
    private fun cHolTxt() = if (isLightTheme) "#DC2626" else "#FCA5A5"

    private fun toggleTheme() {
        getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("is_light", !isLightTheme).apply()
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        isLightTheme = getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
            .getBoolean("is_light", false)
        setTheme(
            if (isLightTheme) android.R.style.Theme_DeviceDefault_Light_NoActionBar
            else android.R.style.Theme_DeviceDefault_NoActionBar
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            activeTab = savedInstanceState.getInt("activeTab", 0)
            savedInstanceState.getString("selDate")?.let {
                try { selectedDate = LocalDate.parse(it) } catch (_: Exception) {}
            }
            savedInstanceState.getString("curMonth")?.let {
                try { currentMonthDate = LocalDate.parse(it) } catch (_: Exception) {}
            }
        }
        try {
            buildUi()
            refreshTabStyles()
            refreshReminderBtn()
            renderCalendar()
            renderSelectedDay()
            updateDiffResult()
        } catch (t: Throwable) {
            val trace = Log.getStackTraceString(t)
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(cPage()))
                setPadding(dp(16), dp(24), dp(16), dp(16))
            }
            box.addView(makeText("Calendar ত্রুটি পাওয়া গেছে", 18f, cHolTxt(), bold = true))
            val btnCopy = smallBtn("এরর কপি করুন", "#2563EB", "#FFFFFF") {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Calendar Error", trace))
                Toast.makeText(this, "কপি হয়েছে", Toast.LENGTH_SHORT).show()
            }
            box.addView(btnCopy, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(10); bottomMargin = dp(10) })
            val sc = ScrollView(this)
            sc.addView(makeText(trace, 11.5f, cText()))
            box.addView(sc, LinearLayout.LayoutParams(-1, 0, 1f))
            setContentView(box)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("activeTab", activeTab)
        outState.putString("selDate", selectedDate.toString())
        outState.putString("curMonth", currentMonthDate.toString())
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 301) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted) {
                enablePanjikaReminder(true)
            } else {
                Toast.makeText(this, "নোটিফিকেশন পারমিশন দেওয়া হয়নি", Toast.LENGTH_SHORT).show()
                refreshReminderBtn()
            }
        }
    }

    private fun refreshTabStyles() {
        tabButtons.forEachIndexed { idx, b ->
            val act = idx == activeTab
            b.background = roundBg(if (act) "#2563EB" else cCard(), 10, if (act) "#60A5FA" else cStroke())
            b.setTextColor(Color.parseColor(if (act) "#FFFFFF" else cSubText()))
        }
        calPanel.visibility = if (activeTab == 0) View.VISIBLE else View.GONE
        diffPanel.visibility = if (activeTab == 1) View.VISIBLE else View.GONE
    }

    private fun togglePanjikaReminder() {
        val current = CalendarStore.isPanjikaReminderEnabled(this)
        if (!current) {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 301)
                return
            }
            enablePanjikaReminder(true)
        } else {
            enablePanjikaReminder(false)
        }
    }

    private fun enablePanjikaReminder(enable: Boolean) {
        CalendarStore.setPanjikaReminderEnabled(this, enable)
        PanjikaReceiver.scheduleDaily(this, enable)
        refreshReminderBtn()
        val msg = if (enable) "একাদশী, পূর্ণিমা ও অমাবস্যার সকালের রিমাইন্ডার চালু হয়েছে" else "পঞ্জিকা রিমাইন্ডার বন্ধ হয়েছে"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun refreshReminderBtn() {
        val on = CalendarStore.isPanjikaReminderEnabled(this)
        btnPanjikaReminder.text = if (on) "🔔 রিমাইন্ডার: চালু" else "🔕 রিমাইন্ডার: বন্ধ"
        btnPanjikaReminder.background = roundBg(
            if (on) "#059669" else cCell(),
            10,
            if (on) "#10B981" else cStroke()
        )
        btnPanjikaReminder.setTextColor(Color.parseColor(if (on) "#FFFFFF" else cSubText()))
    }

    private fun renderCalendar() {
        val year = currentMonthDate.year
        val month = currentMonthDate.monthValue
        tvMonthTitle.text = "${BanglaCalendar.EN_MONTHS_BN[month - 1]} ${BanglaCalendar.toBanglaDigits(year)}"

        val firstBn = BanglaCalendar.fromGregorian(currentMonthDate)
        val lastDay = currentMonthDate.lengthOfMonth()
        val lastBn = BanglaCalendar.fromGregorian(currentMonthDate.withDayOfMonth(lastDay))
        tvBanglaMonthHeader.text = if (firstBn.monthName == lastBn.monthName) {
            "${firstBn.monthName} ${BanglaCalendar.toBanglaDigits(firstBn.year)} • ${firstBn.season}কাল"
        } else {
            "${firstBn.monthName} – ${lastBn.monthName} ${BanglaCalendar.toBanglaDigits(lastBn.year)}"
        }

        gridContainer.removeAllViews()

        val weekDays = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")
        val headerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in weekDays.indices) {
            val isFriSat = (i == 5 || i == 6)
            val tv = makeText(weekDays[i], 11.5f, if (isFriSat) "#F87171" else cSubText(), bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, dp(6))
            }
            headerRow.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
        }
        gridContainer.addView(headerRow)

        val holidays = CalendarStore.getHolidaysForMonth(year, month).associateBy { it.day }
        val hinduFestivals = CalendarStore.getHinduFestivalsForMonth(year, month).groupBy { it.day }
        val noteDays = CalendarStore.noteDateKeysForMonth(this, year, month)
        val today = LocalDate.now()

        val firstCol = currentMonthDate.dayOfWeek.value % 7
        var dayCounter = 1
        var started = false

        val panjikaSpecials = ArrayList<Pair<Int, PanjikaInfo>>()

        while (dayCounter <= lastDay) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (col in 0..6) {
                if (!started && col == firstCol) started = true
                if (!started || dayCounter > lastDay) {
                    row.addView(View(this), LinearLayout.LayoutParams(0, dp(52), 1f))
                } else {
                    val d = dayCounter
                    val cellDate = LocalDate.of(year, month, d)
                    val bn = BanglaCalendar.fromGregorian(cellDate)
                    val pan = HinduPanjika.forDate(cellDate)
                    if (pan.isEkadashi || pan.isPurnima || pan.isAmavasya) {
                        panjikaSpecials.add(d to pan)
                    }

                    val isToday = cellDate == today
                    val isSelected = cellDate == selectedDate
                    val isHoliday = holidays.containsKey(d)
                    val isPuja = hinduFestivals.containsKey(d)
                    val isFriSat = (col == 5 || col == 6)
                    val hasNote = noteDays.contains(d)

                    val cell = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(2), dp(3), dp(2), dp(3))
                        background = when {
                            isSelected -> roundBg("#2563EB", 10, "#93C5FD")
                            isToday -> roundBg(if (isLightTheme) "#DBEAFE" else "#1E3A8A", 10, "#38BDF8")
                            isPuja -> roundBg(cPujaBg(), 10, if (isLightTheme) "#F59E0B" else "#78350F")
                            else -> roundBg(cCell(), 10)
                        }
                        setOnClickListener {
                            selectedDate = cellDate
                            renderCalendar()
                            renderSelectedDay()
                        }
                    }

                    val enColor = when {
                        isSelected -> "#FFFFFF"
                        isToday -> if (isLightTheme) "#1E3A8A" else "#FFFFFF"
                        isHoliday || isFriSat -> if (isLightTheme) "#DC2626" else "#FCA5A5"
                        isPuja -> cAccentPuja()
                        else -> cText()
                    }
                    val badgeTxt = when {
                        isPuja -> "🪔"
                        pan.badge.isNotEmpty() -> pan.badge
                        else -> ""
                    }
                    val tvEn = makeText(
                        d.toString() + if (badgeTxt.isNotEmpty()) badgeTxt else "",
                        13f,
                        enColor,
                        bold = true
                    ).apply { gravity = Gravity.CENTER }

                    val dotStr = (if (isHoliday) "•" else "") + (if (hasNote) "◦" else "")
                    val tvBn = makeText(
                        BanglaCalendar.toBanglaDigits(bn.day) + if (dotStr.isNotEmpty()) " $dotStr" else "",
                        9.5f,
                        if (isSelected) "#DBEAFE" else if (isHoliday) "#F87171" else cMuted()
                    ).apply { gravity = Gravity.CENTER }

                    cell.addView(tvEn)
                    cell.addView(tvBn)
                    row.addView(cell, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    })
                    dayCounter++
                }
            }
            gridContainer.addView(row)
        }

        // Month Hindu Panjika & Puja list
        monthPanjikaContainer.removeAllViews()
        val mPujas = CalendarStore.getHinduFestivalsForMonth(year, month)
        if (mPujas.isEmpty() && panjikaSpecials.isEmpty()) {
            monthPanjikaContainer.addView(makeText("এই মাসে বিশেষ তিথি/পূজা নেই।", 12f, cMuted()))
        } else {
            for (p in mPujas) {
                val line = "🪔 ${BanglaCalendar.toBanglaDigits(p.day)} ${BanglaCalendar.EN_MONTHS_BN[month - 1]} — ${p.title}"
                monthPanjikaContainer.addView(makeText(line, 12.2f, cAccentPuja(), bold = true).apply {
                    setPadding(0, dp(3), 0, dp(3))
                })
            }
            for ((dayNum, pan) in panjikaSpecials) {
                val label = when {
                    pan.isEkadashi -> "🙏 ${BanglaCalendar.toBanglaDigits(dayNum)} ${BanglaCalendar.EN_MONTHS_BN[month - 1]} — একাদশী (${pan.paksha})"
                    pan.isPurnima -> "🌕 ${BanglaCalendar.toBanglaDigits(dayNum)} ${BanglaCalendar.EN_MONTHS_BN[month - 1]} — পূর্ণিমা"
                    else -> "🌑 ${BanglaCalendar.toBanglaDigits(dayNum)} ${BanglaCalendar.EN_MONTHS_BN[month - 1]} — অমাবস্যা"
                }
                monthPanjikaContainer.addView(makeText(label, 12f, cSubText()).apply {
                    setPadding(0, dp(2), 0, dp(2))
                })
            }
        }

        // Month Holidays list
        monthHolidayContainer.removeAllViews()
        val mHols = CalendarStore.getHolidaysForMonth(year, month)
        if (mHols.isEmpty()) {
            monthHolidayContainer.addView(makeText("এই মাসে নির্ধারিত সরকারি ছুটি নেই।", 12f, cMuted()))
        } else {
            for (h in mHols) {
                val line = "${BanglaCalendar.toBanglaDigits(h.day)} ${BanglaCalendar.EN_MONTHS_BN[month - 1]} — ${h.title}" +
                    if (h.note.isNotEmpty()) " (${h.note})" else ""
                monthHolidayContainer.addView(makeText("• $line", 12f, cHolTxt()).apply {
                    setPadding(0, dp(3), 0, dp(3))
                })
            }
        }
    }

    private fun renderSelectedDay() {
        val bn = BanglaCalendar.fromGregorian(selectedDate)
        val pan = HinduPanjika.forDate(selectedDate)
        val enMonth = BanglaCalendar.EN_MONTHS_BN[selectedDate.monthValue - 1]
        tvSelectedHeader.text = "${BanglaCalendar.toBanglaDigits(selectedDate.dayOfMonth)} $enMonth ${BanglaCalendar.toBanglaDigits(selectedDate.year)}"
        tvSelectedBangla.text = "${BanglaCalendar.toBanglaDigits(bn.day)} ${bn.monthName} ${BanglaCalendar.toBanglaDigits(bn.year)}  •  ${bn.season}কাল"
        tvSelectedTithi.text = "তিথি: ${pan.summary}"

        selectedDetailsContainer.removeAllViews()

        val pujas = CalendarStore.hinduFestivalsOn(selectedDate)
        for (p in pujas) {
            val box = makeText("🪔 ${p.title}", 12.5f, cAccentPuja(), bold = true).apply {
                background = roundBg(cPujaBg(), 10, if (isLightTheme) "#F59E0B" else "#78350F")
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }
            selectedDetailsContainer.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }

        val hols = CalendarStore.holidaysOn(selectedDate)
        for (h in hols) {
            val box = makeText("🎉 ${h.title}" + if (h.note.isNotEmpty()) "\n(${h.note})" else "", 12.5f, cHolTxt(), bold = true).apply {
                background = roundBg(cHolBg(), 10)
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }
            selectedDetailsContainer.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }

        val notes = CalendarStore.notesForDate(this, selectedDate)
        if (notes.isEmpty()) {
            selectedDetailsContainer.addView(makeText("এই তারিখে কোনো ব্যক্তিগত নোট নেই।", 12f, cMuted()))
        } else {
            for (n in notes) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = roundBg(cCell(), 10, cStroke())
                    setPadding(dp(10), dp(8), dp(8), dp(8))
                }
                row.addView(makeText("📌 ${n.text}", 12.5f, cText()), LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(smallBtn("এডিট", cCard(), cSubText()) { showNoteDialog(n) })
                row.addView(smallBtn("মুছুন", cHolBg(), cHolTxt()) {
                    AlertDialog.Builder(this)
                        .setTitle("নোট মুছবেন?")
                        .setMessage(n.text)
                        .setPositiveButton("মুছুন") { _, _ ->
                            CalendarStore.deleteNote(this, n.id)
                            renderCalendar()
                            renderSelectedDay()
                        }
                        .setNegativeButton("না", null)
                        .show()
                })
                selectedDetailsContainer.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
            }
        }
    }

    private fun showNoteDialog(existing: DayNote?) {
        val et = EditText(this).apply {
            hint = "নোট বা রিমাইন্ডার লিখুন..."
            setText(existing?.text ?: "")
        }
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "নতুন নোট যোগ করুন" else "নোট এডিট করুন")
            .setView(et)
            .setPositiveButton("সেভ") { _, _ ->
                val txt = et.text.toString().trim()
                if (txt.isEmpty()) return@setPositiveButton
                if (existing == null) CalendarStore.addNote(this, selectedDate, txt)
                else CalendarStore.updateNote(this, existing.id, txt)
                renderCalendar()
                renderSelectedDay()
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun showJumpMonthDialog() {
        val months = BanglaCalendar.EN_MONTHS_BN
        AlertDialog.Builder(this)
            .setTitle("মাস বেছে নিন (${BanglaCalendar.toBanglaDigits(currentMonthDate.year)})")
            .setItems(months) { _, which ->
                currentMonthDate = currentMonthDate.withMonth(which + 1)
                renderCalendar()
            }
            .setNeutralButton("বছর বদলান") { _, _ -> showJumpYearDialog() }
            .show()
    }

    private fun showJumpYearDialog() {
        val years = Array(11) { idx -> (2022 + idx).toString() }
        AlertDialog.Builder(this)
            .setTitle("বছর বেছে নিন")
            .setItems(years) { _, which ->
                currentMonthDate = currentMonthDate.withYear(2022 + which)
                renderCalendar()
            }
            .show()
    }

    private fun showBackupDialog() {
        val opts = arrayOf("📤 সব নোট ক্লিপবোর্ডে ব্যাকআপ", "📥 ব্যাকআপ থেকে রিস্টোর")
        AlertDialog.Builder(this)
            .setTitle("নোট ব্যাকআপ ও রিস্টোর")
            .setItems(opts) { _, which ->
                if (which == 0) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Calendar Notes", CalendarStore.exportNotesJson(this)))
                    Toast.makeText(this, "সব নোট ক্লিপবোর্ডে কপি হয়েছে", Toast.LENGTH_SHORT).show()
                } else {
                    val et = EditText(this).apply { hint = "এখানে JSON পেস্ট করুন" }
                    AlertDialog.Builder(this)
                        .setTitle("নোট রিস্টোর")
                        .setView(et)
                        .setPositiveButton("রিস্টোর") { _, _ ->
                            try {
                                val c = CalendarStore.importNotesJson(this, et.text.toString())
                                renderCalendar()
                                renderSelectedDay()
                                Toast.makeText(this, "${c}টি নোট যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {
                                Toast.makeText(this, "সঠিক ব্যাকআপ নয়", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .setNegativeButton("বাতিল", null)
                        .show()
                }
            }
            .show()
    }

    private fun updateDiffResult() {
        btnDate1.text = "তারিখ ১: $diffDate1"
        btnDate2.text = "তারিখ ২: $diffDate2"
        val start = if (diffDate1.isBefore(diffDate2)) diffDate1 else diffDate2
        val end = if (diffDate1.isBefore(diffDate2)) diffDate2 else diffDate1
        val p = Period.between(start, end)
        val totalDays = ChronoUnit.DAYS.between(start, end)
        val weeks = totalDays / 7
        val remDays = totalDays % 7
        tvDiffResult.text =
            "${BanglaCalendar.toBanglaDigits(p.years)} বছর  ${BanglaCalendar.toBanglaDigits(p.months)} মাস  ${BanglaCalendar.toBanglaDigits(p.days)} দিন\n\n" +
            "মোট দিন: ${BanglaCalendar.toBanglaDigits(totalDays.toString())} দিন\n" +
            "সপ্তাহ হিসেবে: ${BanglaCalendar.toBanglaDigits(weeks.toString())} সপ্তাহ ${BanglaCalendar.toBanglaDigits(remDays.toString())} দিন"
    }

    private fun pickDate(initial: LocalDate, onPicked: (LocalDate) -> Unit) {
        DatePickerDialog(this, { _, y, m, d ->
            onPicked(LocalDate.of(y, m + 1, d))
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(cPage()))
            setPadding(dp(14), dp(22), dp(14), dp(12))
        }

        // Top Bar
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(makeText("📅 Calendar", 20f, cText(), bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(smallBtn("আজ", if (isLightTheme) "#DBEAFE" else "#1E3A8A", if (isLightTheme) "#1D4ED8" else "#93C5FD") {
            val now = LocalDate.now()
            currentMonthDate = now.withDayOfMonth(1)
            selectedDate = now
            renderCalendar()
            renderSelectedDay()
        })
        head.addView(smallBtn("ব্যাকআপ", cCard(), cSubText()) { showBackupDialog() })
        head.addView(smallBtn(if (isLightTheme) "🌙" else "☀️", cCard(), cText()) { toggleTheme() })
        root.addView(head, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        // Tabs
        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val bCal = Button(this).apply {
            text = "ক্যালেন্ডার ও পঞ্জিকা"
            textSize = 12.5f
            isAllCaps = false
            minHeight = 0; minimumHeight = 0
            setPadding(dp(6), dp(8), dp(6), dp(8))
            setOnClickListener { activeTab = 0; refreshTabStyles() }
        }
        val bDiff = Button(this).apply {
            text = "তারিখ ব্যবধান ও বয়স"
            textSize = 12.5f
            isAllCaps = false
            minHeight = 0; minimumHeight = 0
            setPadding(dp(6), dp(8), dp(6), dp(8))
            setOnClickListener { activeTab = 1; refreshTabStyles() }
        }
        tabButtons = listOf(bCal, bDiff)
        tabRow.addView(bCal, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        tabRow.addView(bDiff, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(tabRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        // 1. CALENDAR PANEL
        val scroll = ScrollView(this)
        calPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val calCard = cardLayout()
        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val btnPrev = smallBtn("◀", cCell(), cText()) {
            currentMonthDate = currentMonthDate.minusMonths(1)
            renderCalendar()
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setOnClickListener { showJumpMonthDialog() }
        }
        tvMonthTitle = makeText("", 17f, cText(), bold = true).apply { gravity = Gravity.CENTER }
        tvBanglaMonthHeader = makeText("", 11.5f, cAccentBn()).apply { gravity = Gravity.CENTER }
        titleCol.addView(tvMonthTitle); titleCol.addView(tvBanglaMonthHeader)

        val btnNext = smallBtn("▶", cCell(), cText()) {
            currentMonthDate = currentMonthDate.plusMonths(1)
            renderCalendar()
        }
        navRow.addView(btnPrev)
        navRow.addView(titleCol, LinearLayout.LayoutParams(0, -2, 1f))
        navRow.addView(btnNext)
        calCard.addView(navRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        gridContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        calCard.addView(gridContainer)
        calPanel.addView(calCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // Selected Day Card
        val selCard = cardLayout()
        val selTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val selTitles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tvSelectedHeader = makeText("", 15.5f, cText(), bold = true)
        tvSelectedBangla = makeText("", 12f, cAccentGreen(), bold = true)
        tvSelectedTithi = makeText("", 12f, cAccentPuja(), bold = true)
        selTitles.addView(tvSelectedHeader)
        selTitles.addView(tvSelectedBangla)
        selTitles.addView(tvSelectedTithi)

        val btnAddNote = smallBtn("+ নোট", "#2563EB", "#FFFFFF") { showNoteDialog(null) }
        selTop.addView(selTitles, LinearLayout.LayoutParams(0, -2, 1f))
        selTop.addView(btnAddNote)
        selCard.addView(selTop)

        selectedDetailsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        selCard.addView(selectedDetailsContainer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        calPanel.addView(selCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // Month Hindu Panjika & Puja Card
        val panCard = cardLayout()
        val panTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        panTop.addView(makeText("🪔 পঞ্জিকা, তিথি ও পূজা", 13.5f, cText(), bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        btnPanjikaReminder = Button(this).apply {
            textSize = 11f
            isAllCaps = false
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(9), dp(6), dp(9), dp(6))
            setOnClickListener { togglePanjikaReminder() }
        }
        panTop.addView(btnPanjikaReminder)
        panCard.addView(panTop)
        monthPanjikaContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        panCard.addView(monthPanjikaContainer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        calPanel.addView(panCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // Month Holidays Card
        val holCard = cardLayout()
        holCard.addView(makeText("🇧🇩 এই মাসের সরকারি ছুটি", 13.5f, cText(), bold = true))
        monthHolidayContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        holCard.addView(monthHolidayContainer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        calPanel.addView(holCard)

        scroll.addView(calPanel)

        // 2. DATE DIFF PANEL
        diffPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val diffCard = cardLayout()
        diffCard.addView(makeText("📆 দুটি তারিখের ব্যবধান / বয়স হিসাব", 15f, cText(), bold = true))
        btnDate1 = Button(this).apply {
            isAllCaps = false
            setTextColor(Color.parseColor(cText()))
            background = roundBg(cCell(), 12, cStroke())
            setOnClickListener { pickDate(diffDate1) { diffDate1 = it; updateDiffResult() } }
        }
        btnDate2 = Button(this).apply {
            isAllCaps = false
            setTextColor(Color.parseColor(cText()))
            background = roundBg(cCell(), 12, cStroke())
            setOnClickListener { pickDate(diffDate2) { diffDate2 = it; updateDiffResult() } }
        }
        tvDiffResult = makeText("", 15.5f, cAccentGreen(), bold = true).apply {
            background = roundBg(cCell(), 14, cStroke())
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        diffCard.addView(btnDate1, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        diffCard.addView(btnDate2, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        diffCard.addView(tvDiffResult, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        diffPanel.addView(diffCard)

        root.addView(diffPanel, LinearLayout.LayoutParams(-1, -2))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
    }

    private fun cardLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundBg(cCard(), 18, cStroke())
        setPadding(dp(14), dp(14), dp(14), dp(14))
    }

    private fun smallBtn(lbl: String, bgHex: String, txtHex: String, onClick: () -> Unit): Button = Button(this).apply {
        text = lbl
        textSize = 12f
        isAllCaps = false
        setTextColor(Color.parseColor(txtHex))
        background = roundBg(bgHex, 10, if (isLightTheme) cStroke() else null)
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(dp(10), dp(7), dp(10), dp(7))
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
        setOnClickListener { onClick() }
    }

    private fun makeText(txt: String, size: Float, colorHex: String, bold: Boolean = false): TextView = TextView(this).apply {
        text = txt
        textSize = size
        setTextColor(Color.parseColor(colorHex))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun roundBg(colorHex: String, radiusDp: Int, strokeHex: String? = null): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(colorHex))
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeHex != null) setStroke(dp(1), Color.parseColor(strokeHex))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
