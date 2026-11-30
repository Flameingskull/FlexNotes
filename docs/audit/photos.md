# Function audit: photos

> No full audit yet: rows from build gates only.
> Build gate 1.0.200: 3 functions checked (#330, Photo Compare colours; working tree over e67bae8, before CI ran the tests named).
> Build gate 1.0.202: 6 functions checked (#370 and #371, Photo Compare; working tree over 3589faf, before CI ran the tests named).
> Build gate 1.0.204: 1 function checked (#334, the photo comment sheet; working tree over 8a66dc5).
> Build gate 1.0.206: 2 functions checked (#392 the reminder from the ⋮ menu, #381 the comment when the phone turns; working tree over f35add9, before CI ran the tests named).
> Results: 4 Proved, 3 Read OK, 0 Fails, 1 Gap, 0 Not checked.

`Proved` here names a test that drives the function. A green release is what confirms it.

## Files

| File | Read in full |
| --- | --- |
| ui/PhotoViewerScreen.kt | No (build gate: changed functions only; `CompareScreen`, `compareRows`, `shareCompare` and the comment sheet in `PhotoViewerScreen` read in full) |
| ui/PhotosScreen.kt | No (build gate: changed functions only; the top bar ⋮ menu and the sheets at the end of `PhotosScreen` read in full) |

## Functions

| Function | Expected | Where | Result | Evidence | Issue |
| --- | --- | --- | --- | --- | --- |
| Compare row verdict | Each body value judged by its direction, closer to a specific value, or the Plain choice with none | PhotoViewerScreen.kt:376-390 | Proved | PhotoCompareVerdictTest (9 tests, through compareRows on a snapshot). 1.0.202 (#370): compareRows takes the choice with no default and CompareRow has no delta |  |
| Compare screen change colour | Same colour as the body tracker for the same move; the Settings choice applies at once; signed number stays | PhotoViewerScreen.kt:331, :344 | Read OK | compareRows(snap, da, db, plainWhenNoGoal()) then verdictColour(row.better, onSurface). No screen test reads the colour |  |
| Compare with the newer photo on the left | Change and colour describe progress from the earlier date to the later one | PhotoViewerScreen.kt:383-388 | Proved | Fixed in 1.0.202 (#371): earlier and later chosen by date (da <= db), so after Swap a waist from 92 to 90 cm reads -2 and, with Down is good, green. PhotoCompareVerdictTest.theChangeRunsEarlierToLaterWhicheverSideEachPhotoIsOn (same change both ways, columns stay under their photos) | #371 |
| The screen says which way the change runs | A line under the body values says the change runs from the earlier photo to the later one | PhotoViewerScreen.kt:348-351; strings.xml pv_change_note | Read OK | Shown whenever there are body value rows, above the nearest-value note. No test asserts it |  |
| Equal distance from a specific value in Photo Compare | No colour, either order | PhotoViewerScreen.kt:388 | Proved | PhotoCompareVerdictTest.equalDistanceFromATargetHasNoColourInPhotoCompare (92 and 90 around 91, both orders) | #371 |
| Shared or saved compare image's change | The figure reads the same way as the screen and says which way it runs | PhotoViewerScreen.kt:439-440; FrameRenderer.kt:332-335 | Gap | This build (#371). The image writes "<right value>  <change>" under the right photo, and the change now runs earlier to later. After Swap (newer photo left: 90 cm, right: 92 cm), the image's right column reads "92  -2", as if the right-hand 92 had fallen by 2; before this build it read "92  +2" (right minus left). The image has no line saying the change runs from the earlier photo, as the screen now has. Expected: the change beside the later photo's value, or the screen's note in the footer | #371 |
| Photo comment sheet keeps a typed comment | A changed comment survives a tap outside, a drag, Back and turning the phone; Cancel and Save still close | PhotoViewerScreen.kt:233-248 | Read OK | `rememberDirty(text.trim())` passed as `dirty`. Build gate 1.0.206 (#381): `text` is now `rememberSaveable(current.id)` and `editNote` is saved (:116), so turning the phone keeps the typing. No test opens this sheet (SheetRotationTest has no photo comment case) | #334, #381 |
| Photos ⋮ › Progress photo reminder (#392) | Opens the reminder's schedule sheet; what is saved is what Settings › Reminders shows and what rings | PhotosScreen.kt:218, :417 | Proved | Always in the ⋮ menu (not only with photos), open flag saved (`state.saved("reminderSheet")`). ReminderScheduleSheetTest.photosMenuSetsAnEveryTwoWeeksReminderWithRealDates: on, Every few weeks, "Next: Sun 1 Nov, Sun 15 Nov, Sun 29 Nov", saved every 2 weeks on Sunday from Fri 30 Oct. Typing the number fails (settings-data F1) | #392 |
