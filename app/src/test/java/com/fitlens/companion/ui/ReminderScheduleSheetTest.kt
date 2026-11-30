package com.fitlens.companion.ui

import android.Manifest
import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.fitlens.companion.R
import com.fitlens.companion.data.Dates
import com.fitlens.companion.data.LogKind
import com.fitlens.companion.data.LogPattern
import com.fitlens.companion.data.LogReminder
import com.fitlens.companion.data.LogReminderSet
import com.fitlens.companion.data.LogReminders
import com.fitlens.companion.data.Settings
import com.fitlens.companion.data.PortableSettings
import com.fitlens.companion.data.BodyPart
import com.fitlens.companion.data.MeasurementDef
import com.fitlens.companion.data.Snapshot
import com.fitlens.companion.ui.RemindersPage
import com.fitlens.companion.ui.scheduleText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * #332 the way a person reaches it: the ⋮ menu on Photos and on the Body tracker, and the Schedule row on Settings ›
 * Reminders, open the one schedule sheet; what it saves is what Settings shows and what rings. The fixture's clock is
 * Friday 30 October 2026, 10:00.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h3200dp-mdpi")
class ReminderScheduleSheetTest : FunctionTest() {

    private val f = LongHistoryFixture

    private fun str(id: Int, vararg args: Any): String = app.getString(id, *args)

    private fun stored(kind: LogKind): LogReminder = LogReminderSet.decode(Settings.current().logReminders).of(kind)

    /** "Next: " and the next three dates of [kind] as saved, from the function the alarm uses. */
    private fun nextText(kind: LogKind): String = str(
        R.string.lr_next,
        LogReminders.upcoming(stored(kind), Dates.nowDateTime()).joinToString(", ") { Dates.day(it.toLocalDate().format(Dates.ISO)) }
    )

    /** The fixture with a Body tracker of Bodyweight, Waist, Chest and Hips; Chest switched off unless [chestOn]. */
    private fun measureSnap(chestOn: Boolean): Snapshot {
        val base = f.snapshot()
        val defs = listOf(
            MeasurementDef(f.BODYWEIGHT, "kg", 0, 0, 0.0, true),
            MeasurementDef(f.WAIST, "cm", 1, 0, 0.0, true),
            MeasurementDef("Chest", "cm", 2, 0, 0.0, chestOn),
            MeasurementDef("Hips", "cm", 3, 0, 0.0, true)
        )
        return Snapshot(base.library, base.setPart, base.notes, BodyPart(defs, emptyList(), "kg"), base.photoPart, "kg", base.photoDir)
    }

    /** The phone's settings outlive a test: each one starts with no reminders stored. */
    @Before
    fun noReminders() = runBlocking { Settings.updateDeviceNow { it.copy(logReminders = null) } }

    @Test
    fun photosMenuSetsAnEveryTwoWeeksReminderWithRealDates() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        openScreen(f.snapshot()) { s -> PhotosScreen(s, nav) }
        tap(str(R.string.cmn_more_options))
        tap(str(R.string.lr_photos))
        tap(str(R.string.lr_sched_on))
        // Switching it on explains why it needs notifications, as Settings › Reminders does.
        assertShows(str(R.string.lr_notify_why))
        tap(str(R.string.notify_ask_not_now))
        tap(str(R.string.lr_pat_weeks), scroll = true)
        // Sundays every 2 weeks from today, Friday 30 October: this Sunday, then every other one.
        val expected = str(R.string.lr_next, "Sun 1 Nov, Sun 15 Nov, Sun 29 Nov")
        assertShows(expected)
        tap(str(R.string.lr_save))
        val r = stored(LogKind.PHOTOS)
        assertEquals(true, r.on)
        assertEquals(LogPattern.EVERY_WEEKS, r.pattern)
        assertEquals(2, r.every)
        assertEquals(f.END, r.start)
        assertEquals(setOf(7), r.days)
        // What the sheet showed is what the alarm will use.
        assertEquals(expected, nextText(LogKind.PHOTOS))
    }
    @Test
    fun bodyTrackerMenuSetsTheThirtyFirstWhichShorterMonthsMoveToTheirLastDay() {
        openScreen(f.snapshot()) { s -> BodyScreen(s, nav) }
        tap(str(R.string.cmn_more_options))
        tap(str(R.string.lr_measure))
        tap(str(R.string.lr_sched_on))
        if (shows(str(R.string.notify_ask_not_now))) tap(str(R.string.notify_ask_not_now))
        // The measurements it is for are picked in this same sheet; none are picked yet.
        assertShows(str(R.string.lr_measures_none))
        tap(str(R.string.lr_pat_month), scroll = true)
        // The day of the month starts at today's, the 30th; one step up is the 31st.
        tap(str(R.string.sv_increase, str(R.string.lr_month_day_label)))
        assertShows(str(R.string.lr_month_short_note))
        val expected = str(R.string.lr_next, "Sat 31 Oct, Mon 30 Nov, Thu 31 Dec")
        assertShows(expected)
        tap(str(R.string.lr_save))
        val r = stored(LogKind.MEASUREMENTS)
        assertEquals(true, r.on)
        assertEquals(LogPattern.MONTH_DAY, r.pattern)
        assertEquals(31, r.monthDay)
        assertEquals(expected, nextText(LogKind.MEASUREMENTS))
        // The weigh-in reminder, on the same menu, was left alone.
        assertEquals(false, stored(LogKind.WEIGH_IN).on)
    }
    @Test
    fun settingsRemindersShowsTheSameScheduleOpensTheSameSheetAndSwitchesItOff() {
        val r = LogReminder(LogKind.MEASUREMENTS, true, "08:00", setOf(7), LogPattern.MONTH_DAY, start = f.END, monthDay = 31)
        runBlocking { Settings.updateDeviceNow { it.copy(logReminders = LogReminderSet().with(r).encode()) } }
        openScreen(f.snapshot()) { Column { RemindersPage() } }
        val summary = scheduleText(app, r, PortableSettings().weekStart)
        assertShows(summary)
        tap(summary)
        // The same dates the Body tracker's sheet showed for this schedule.
        assertShows(str(R.string.lr_next, "Sat 31 Oct, Mon 30 Nov, Thu 31 Dec"))
        tap(str(R.string.lr_sched_on))
        tap(str(R.string.lr_save))
        val saved = stored(LogKind.MEASUREMENTS)
        assertEquals(false, saved.on)
        assertEquals(LogPattern.MONTH_DAY, saved.pattern)
        assertEquals(31, saved.monthDay)
    }
    @Test
    fun theMeasurementsReminderIsForTheMeasurementsPickedInItsSheet() {
        val s = f.snapshot()
        // The sheet drawn alone, so a chip isn't confused with the Body tracker's row of the same name.
        openScreen(s) { snap -> ReminderScheduleSheet(LogKind.MEASUREMENTS, snap) {} }
        // None picked yet: it says so, and staying quiet waits for a pick. The weight has its own reminder.
        assertShows(str(R.string.lr_measures_none))
        assertShows(str(R.string.lr_quiet_measure_none))
        assertNotShows(f.BODYWEIGHT)
        tap(f.WAIST, scroll = true)
        assertShows(str(R.string.lr_measures_picked, f.WAIST))
        assertShows(str(R.string.lr_quiet_measure))
        tap(str(R.string.lr_save))
        val saved = stored(LogKind.MEASUREMENTS)
        assertEquals(listOf(f.WAIST), saved.measures)
        assertEquals(true, saved.quiet)
        // Settings › Reminders' Schedule row names it, through the same summary.
        assertEquals(true, scheduleText(app, saved, PortableSettings().weekStart, s).endsWith(" · " + f.WAIST))
    }
    @Test
    fun settingsRemindersAsksForDaysOnlyWhenAWeekdayPatternHasNone() {
        // Both on, neither can ring: the weigh-in repeats on set days but has none; the photos one repeats every few
        // days and has no start date. Only the weigh-in has days to pick, so only it says "Pick at least one day".
        val weigh = LogReminder(LogKind.WEIGH_IN, true, "07:30", emptySet())
        val photos = LogReminder(LogKind.PHOTOS, true, "08:00", emptySet(), LogPattern.EVERY_DAYS)
        runBlocking { Settings.updateDeviceNow { it.copy(logReminders = LogReminderSet().with(weigh).with(photos).encode()) } }
        openScreen(f.snapshot()) { Column { RemindersPage() } }
        assertEquals(1, drawn().count { it == str(R.string.lr_no_days) })
        // The photos one says what it does need, a start date, in the same words as its sheet.
        assertEquals(1, drawn().count { it == str(R.string.lr_no_start) })
    }
    @Test
    fun typingANewNumberOfDaysReplacesTheOldOne() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        openScreen(f.snapshot()) { snap -> ReminderScheduleSheet(LogKind.PHOTOS, snap) {} }
        tap(str(R.string.lr_sched_on))
        if (shows(str(R.string.notify_ask_not_now))) tap(str(R.string.notify_ask_not_now))
        tap(str(R.string.lr_pat_days), scroll = true)
        val field = compose.onNode(hasSetTextAction() and hasContentDescription(str(R.string.lr_every_days_label)))
        // Emptied, or a 0, leaves the number alone: still every 2 days from today, Friday 30 October.
        field.performTextClearance()
        field.performTextInput("0")
        compose.waitForIdle()
        assertShows(str(R.string.lr_next, "Sun 1 Nov, Tue 3 Nov, Thu 5 Nov"))
        // Emptied, then 10: every 10 days, not 210.
        field.performTextClearance()
        field.performTextInput("10")
        compose.waitForIdle()
        val expected = str(R.string.lr_next, "Mon 9 Nov, Thu 19 Nov, Sun 29 Nov")
        assertShows(expected)
        tap(str(R.string.lr_save))
        val r = stored(LogKind.PHOTOS)
        assertEquals(LogPattern.EVERY_DAYS, r.pattern)
        assertEquals(10, r.every)
        assertEquals(expected, nextText(LogKind.PHOTOS))
    }
    @Test
    fun aFortnightlyReminderOnEveryDayNamesTheDays() {
        val weekStart = PortableSettings().weekStart
        val all = LogReminder(LogKind.WEIGH_IN, true, "07:30", (1..7).toSet(), LogPattern.EVERY_WEEKS, every = 2, start = f.END)
        val on = " · Every 2 weeks on "
        assertEquals(true, scheduleText(app, all, weekStart).endsWith(on + "Mon, Tue, Wed, Thu, Fri, Sat, Sun"))
        // Mon to Fri and the weekend are named the same way; with no days it says so.
        assertEquals(true, scheduleText(app, all.copy(days = (1..5).toSet()), weekStart).endsWith(on + "Mon, Tue, Wed, Thu, Fri"))
        assertEquals(true, scheduleText(app, all.copy(days = setOf(6, 7)), weekStart).endsWith(on + "Sat, Sun"))
        assertEquals(true, scheduleText(app, all.copy(days = emptySet()), weekStart).endsWith(on + str(R.string.lr_no_days_value)))
        // On set days keeps "Every day", which reads well there.
        assertEquals(true, scheduleText(app, all.copy(pattern = LogPattern.WEEKDAYS), weekStart).endsWith(" · " + str(R.string.lr_every_day)))
        // Settings › Reminders shows the same words on the weigh-in's Schedule row.
        runBlocking { Settings.updateDeviceNow { it.copy(logReminders = LogReminderSet().with(all).encode()) } }
        openScreen(f.snapshot()) { Column { RemindersPage() } }
        assertShows(scheduleText(app, all, weekStart))
    }
    @Test
    fun aHiddenMeasurementStaysPickedWhenAnotherIsPicked() {
        // For Waist and Chest; Chest is then switched off on the Body tracker.
        val r = LogReminder(LogKind.MEASUREMENTS, true, "08:00", setOf(7), measures = listOf(f.WAIST, "Chest"))
        runBlocking { Settings.updateDeviceNow { it.copy(logReminders = LogReminderSet().with(r).encode()) } }
        openScreen(measureSnap(chestOn = false)) { snap -> ReminderScheduleSheet(LogKind.MEASUREMENTS, snap) {} }
        // Chest isn't offered while it's off. Picking Hips adds Hips and keeps Chest.
        assertNotShows("Chest")
        tap("Hips", scroll = true)
        assertShows(str(R.string.lr_measures_picked, f.WAIST + ", Hips"))
        tap(str(R.string.lr_save))
        assertEquals(setOf(f.WAIST, "Chest", "Hips"), stored(LogKind.MEASUREMENTS).measures.toSet())
        // Switched back on, the reminder waits for all three again.
        val back = LogReminders.measuresFor(measureSnap(chestOn = true), stored(LogKind.MEASUREMENTS))
        assertEquals(setOf(f.WAIST, "Chest", "Hips"), back.toSet())
    }
    @Test
    fun aCountingReminderWithNoStartDateAsksForOneInItsSheet() {
        val photos = LogReminder(LogKind.PHOTOS, true, "08:00", emptySet(), LogPattern.EVERY_DAYS)
        runBlocking { Settings.updateDeviceNow { it.copy(logReminders = LogReminderSet().with(photos).encode()) } }
        openScreen(f.snapshot()) { snap -> ReminderScheduleSheet(LogKind.PHOTOS, snap) {} }
        // It needs a start date to count from, not a day, and both the sheet and Settings say so the same way.
        assertShows(str(R.string.lr_no_start))
        assertNotShows(str(R.string.lr_no_days))
        assertEquals(R.string.lr_no_start, cantRingReason(photos))
        // Once it has a start date it can ring, and nothing is said.
        assertEquals(null, cantRingReason(photos.copy(start = f.END)))
        assertEquals(R.string.lr_no_days, cantRingReason(photos.copy(pattern = LogPattern.WEEKDAYS)))
    }
    // END OF TESTS
}