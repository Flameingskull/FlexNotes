package com.fitlens.companion.ui

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.fitlens.companion.ui.design.GlassOutlinedButton
import com.fitlens.companion.R
import com.fitlens.companion.data.Dates
import com.fitlens.companion.data.BodyPart
import com.fitlens.companion.data.MRecord
import com.fitlens.companion.data.Snapshot
import com.fitlens.companion.data.Sources
import com.fitlens.companion.data.InjectionSite
import com.fitlens.companion.data.InjectionSites
import com.fitlens.companion.data.MedSchedules
import com.fitlens.companion.data.siteName
import com.fitlens.companion.ui.design.FitSheet
import com.fitlens.companion.ui.design.rememberDirty
import com.fitlens.companion.ui.design.sheetMayClose
import com.fitlens.companion.ui.design.SetCommentSheet
import com.fitlens.companion.ui.SymptomSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val GUARD_TITLE = "Guard test sheet"
private const val GUARD_CLOSED = "Guard test closed"
private const val GUARD_SAVE = "Save it"

/** A sheet with one text field, open until it is closed; shows [GUARD_CLOSED] once it has been. */
@Composable
private fun GuardHost() {
    var open by remember { mutableStateOf(true) }
    if (open) {
        var text by remember { mutableStateOf("") }
        val unsaved = rememberDirty(text.trim())
        FitSheet(
            title = GUARD_TITLE,
            onDismiss = { open = false },
            confirmLabel = GUARD_SAVE,
            onConfirm = { open = false },
            dirty = unsaved
        ) {
            OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
        }
    } else {
        Text(GUARD_CLOSED)
    }
}

/** Shows a real sheet until it calls its close function, then shows [GUARD_CLOSED]. */
@Composable
private fun SiteHost(sheet: @Composable (close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(true) }
    if (open) sheet { open = false } else Text(GUARD_CLOSED)
}

/** A sheet whose two values are "a" and "b, c" at the start; the button makes them "a, b" and "c" (the same joined text). */
@Composable
private fun SameTextHost() {
    var open by remember { mutableStateOf(true) }
    if (open) {
        var first by remember { mutableStateOf("a") }
        var second by remember { mutableStateOf("b, c") }
        val unsaved = rememberDirty(first, second)
        FitSheet(title = GUARD_TITLE, onDismiss = { open = false }, dirty = unsaved) {
            GlassOutlinedButton(onClick = { first = "a, b"; second = "c" }) { Text("Move the comma") }
        }
    } else {
        Text(GUARD_CLOSED)
    }
}

/**
 * A sheet that holds typed values doesn't close on a tap outside, and keeps them (#334). Cancel and Save still close
 * it, and a sheet with nothing typed closes on a tap outside as before. Back is not driven here.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h3200dp-mdpi")
class SheetGuardTest : FunctionTest() {

    private fun open() = openScreen(LongHistoryFixture.snapshot()) { GuardHost() }

    /** Taps the dimmed area outside the sheet: the node Material 3 describes as "Close sheet" that can be clicked. */
    private fun tapOutside() {
        val scrim = compose.onAllNodes(hasContentDescription("Close sheet") and hasClickAction())
        assertTrue("No tap-outside (scrim) node found. On screen: ${drawn().distinct().take(40)}", scrim.fetchSemanticsNodes().isNotEmpty())
        scrim[0].performClick()
        compose.waitForIdle()
    }

    @Test
    fun theRuleRefusesOnlyWhileThereIsUnsavedInput() {
        assertFalse(sheetMayClose(true))
        assertTrue(sheetMayClose(false))
    }

    @Test
    fun typedTextKeepsTheSheetOpenOnATapOutside() {
        open()
        type("abc")
        tapOutside()
        assertShows(GUARD_TITLE)
        assertShows("abc")
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun cancelClosesEvenWithTypedText() {
        open()
        type("abc")
        tap(app.getString(R.string.cancel))
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun saveClosesWithTypedText() {
        open()
        type("abc")
        tap(GUARD_SAVE)
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun anUntouchedSheetClosesOnATapOutside() {
        open()
        assertShows(GUARD_TITLE)
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun theWorkoutCommentKeepsItsTextOnATapOutside() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> WorkoutCommentSheet(snap, LongHistoryFixture.END, close) }
        }
        type("Felt strong today")
        tapOutside()
        assertShows(app.getString(R.string.wk_comment_title))
        assertShows("Felt strong today")
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun theWorkoutCommentClosesOnATapOutsideWhenNothingWasTyped() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> WorkoutCommentSheet(snap, LongHistoryFixture.END, close) }
        }
        assertShows(app.getString(R.string.wk_comment_title))
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun theSetCommentKeepsItsTextOnATapOutsideAndCancelStillCloses() {
        openScreen(LongHistoryFixture.snapshot()) {
            SiteHost { close -> SetCommentSheet(describe = "Set 1", initial = null, onSave = {}, onDismiss = close) }
        }
        type("Left knee twinged")
        tapOutside()
        assertShows(app.getString(R.string.sv_comment))
        assertShows("Left knee twinged")
        tap(app.getString(R.string.cancel))
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun theReferenceRangeKeepsItsNumberOnATapOutside() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            val def = snap.measurementDefs.first { it.name == LongHistoryFixture.BODYWEIGHT }
            SiteHost { close -> ReferenceRangeSheet(def, close) }
        }
        type("65")
        tapOutside()
        assertShows("65")
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun theSetCommentClosesOnATapOutsideWhenNothingWasTyped() {
        openScreen(LongHistoryFixture.snapshot()) {
            SiteHost { close -> SetCommentSheet(describe = "Set 1", initial = null, onSave = {}, onDismiss = close) }
        }
        assertShows(app.getString(R.string.sv_comment))
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun typedTextKeepsTheSheetOpenOnADragDown() {
        open()
        type("abc")
        compose.onNodeWithText(GUARD_TITLE).performTouchInput { swipeDown(startY = 0f, endY = 250f, durationMillis = 300) }
        compose.waitForIdle()
        compose.onNodeWithText(GUARD_SAVE).assertIsDisplayed()
        assertShows("abc")
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun anUntouchedSheetClosesOnADragDown() {
        open()
        compose.onNodeWithText(GUARD_TITLE).performTouchInput { swipeDown(startY = 0f, endY = 250f, durationMillis = 300) }
        compose.waitForIdle()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun theSymptomSheetKeepsANewNameOnATapOutside() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> SymptomSheet(snap, LongHistoryFixture.END, close) }
        }
        type("Headache")
        tapOutside()
        assertShows(app.getString(R.string.sym_sheet_title))
        assertShows("Headache")
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun twoValuesThatJoinToTheSameTextAreStillSeenAsChanged() {
        openScreen(LongHistoryFixture.snapshot()) { SameTextHost() }
        tap("Move the comma")
        tapOutside()
        assertShows(GUARD_TITLE)
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun copyWorkoutKeepsAnUntickedExerciseOnATapOutside() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> CopyOrMoveWorkoutSheet(snap, LongHistoryFixture.END, move = false, onDismiss = close) }
        }
        tap(LongHistoryFixture.BENCH)
        tapOutside()
        assertShows(app.getString(R.string.wk_copy_title))
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun copyWorkoutClosesOnATapOutsideWhenNothingChanged() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> CopyOrMoveWorkoutSheet(snap, LongHistoryFixture.END, move = false, onDismiss = close) }
        }
        assertShows(app.getString(R.string.wk_copy_title))
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun copyPreviousWorkoutKeepsAPickedWorkoutOnATapOutside() {
        val fixture = LongHistoryFixture.snapshot()
        val previous = fixture.setsByDate.keys.filter { it < LongHistoryFixture.END }.max()
        openScreen(fixture) { snap ->
            SiteHost { close -> CopyPreviousWorkoutSheet(snap, LongHistoryFixture.END, close) }
        }
        tap(Dates.day(previous))
        assertShows(app.getString(R.string.wk_what_to_copy))
        tapOutside()
        assertShows(app.getString(R.string.wk_what_to_copy))
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun shareWorkoutKeepsAnUntickedExerciseOnATapOutside() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> ShareWorkoutSheet(snap, LongHistoryFixture.END, close) }
        }
        tap(LongHistoryFixture.BENCH)
        tapOutside()
        assertShows(app.getString(R.string.wk_share_title))
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun shareWorkoutKeepsAChangedOptionOnATapOutside() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> ShareWorkoutSheet(snap, LongHistoryFixture.END, close) }
        }
        tap(app.getString(R.string.wk_options))
        tap(app.getString(R.string.wk_image))
        tap(app.getString(R.string.ex_done))
        tapOutside()
        assertShows(app.getString(R.string.wk_share_title))
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun aDueDoseKeepsAPickedSiteOnATapOutside() {
        val med = LongHistoryFixture.snapshot().medicationView
        val due = MedSchedules.dueOn(med.medPlan, LongHistoryFixture.END).first { it.dose.medication == LongHistoryFixture.SEMAGLUTIDE }
        val suggested = InjectionSites.suggest(med.records, LongHistoryFixture.SEMAGLUTIDE)
        val other = InjectionSite.entries.first { it != suggested }
        openScreen(med) { snap -> SiteHost { close -> DueDoseSheet(snap, due, close) } }
        tap(siteName(app.resources, other), substring = true)
        tapOutside()
        assertShows(app.getString(R.string.md_change_amount))
        assertNotShows(GUARD_CLOSED)
    }

    @Test
    fun aDueDoseClosesOnATapOutsideWhenTheSuggestedSiteIsKept() {
        val med = LongHistoryFixture.snapshot().medicationView
        val due = MedSchedules.dueOn(med.medPlan, LongHistoryFixture.END).first { it.dose.medication == LongHistoryFixture.SEMAGLUTIDE }
        openScreen(med) { snap -> SiteHost { close -> DueDoseSheet(snap, due, close) } }
        assertShows(app.getString(R.string.md_change_amount))
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    /** The fixture's medications with [extra] added to the records, as the Store publishes them after another write. */
    private fun medicationsWith(extra: MRecord): Snapshot {
        val base = LongHistoryFixture.snapshot()
        val meds = base.body.medications
        val body = BodyPart(meds.rawDefs, meds.allRecords + extra, "kg", forMedications = true, plan = meds.plan)
        return Snapshot(base.library, base.setPart, base.notes, body, base.photoPart, "kg", java.io.File("photos"))
    }

    @Test
    fun aDueDoseFollowsANewSuggestionAndStillClosesWhenNothingWasPicked() {
        val med = LongHistoryFixture.snapshot().medicationView
        val due = MedSchedules.dueOn(med.medPlan, LongHistoryFixture.END).first { it.dose.medication == LongHistoryFixture.SEMAGLUTIDE }
        val first = InjectionSites.suggest(med.records, LongHistoryFixture.SEMAGLUTIDE)
        val moved = medicationsWith(MRecord(9_001L, LongHistoryFixture.SEMAGLUTIDE, "mg", LongHistoryFixture.END, "09:00:00", 0.5, null, Sources.FLEXNOTES, site = first.key))
        val next = InjectionSites.suggest(moved.medicationView.records, LongHistoryFixture.SEMAGLUTIDE)
        assertTrue("The suggestion should move to another site", next != first)
        openScreen(med) { snap -> SiteHost { close -> DueDoseSheet(snap, due, close) } }
        show(moved)
        compose.onAllNodes(hasClickAction() and hasContentDescription(siteName(app.resources, next), substring = true))[0].assertIsSelected()
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun aPickedSiteStaysWhenTheSuggestionMovesAndIsTheSiteTakenRecords() {
        val med = LongHistoryFixture.snapshot().medicationView
        val due = MedSchedules.dueOn(med.medPlan, LongHistoryFixture.END).first { it.dose.medication == LongHistoryFixture.SEMAGLUTIDE }
        val first = InjectionSites.suggest(med.records, LongHistoryFixture.SEMAGLUTIDE)
        val moved = medicationsWith(MRecord(9_002L, LongHistoryFixture.SEMAGLUTIDE, "mg", LongHistoryFixture.END, "09:00:00", 0.5, null, Sources.FLEXNOTES, site = first.key))
        val next = InjectionSites.suggest(moved.medicationView.records, LongHistoryFixture.SEMAGLUTIDE)
        val picked = InjectionSite.entries.first { it != first && it != next }
        openScreen(med) { snap -> SiteHost { close -> DueDoseSheet(snap, due, close) } }
        tap(siteName(app.resources, picked), substring = true)
        show(moved)
        compose.onAllNodes(hasClickAction() and hasContentDescription(siteName(app.resources, picked), substring = true))[0].assertIsSelected()
        tapOutside()
        assertShows(app.getString(R.string.md_change_amount))
        assertNotShows(GUARD_CLOSED)
        tap(app.getString(R.string.md_take))
        assertTrue(awaitAppScopeJobs())
        assertShows(GUARD_CLOSED)
        val taken = stored().body.allRecords.filter { it.name == LongHistoryFixture.SEMAGLUTIDE }
        assertEquals(listOf(picked.key), taken.map { it.site })
    }

    @Test
    fun shareWorkoutClosesOnATapOutsideWhenNothingChanged() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> ShareWorkoutSheet(snap, LongHistoryFixture.END, close) }
        }
        assertShows(app.getString(R.string.wk_share_title))
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    @Test
    fun copyPreviousWorkoutClosesOnATapOutsideWhenNothingWasPicked() {
        openScreen(LongHistoryFixture.snapshot()) { snap ->
            SiteHost { close -> CopyPreviousWorkoutSheet(snap, LongHistoryFixture.END, close) }
        }
        assertShows(app.getString(R.string.wk_copy_previous_title))
        tapOutside()
        assertShows(GUARD_CLOSED)
    }

    // END OF TESTS
}
