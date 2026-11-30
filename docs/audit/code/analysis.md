# Code audit: analysis

> No full audit yet: rows from build gates only.
> Build gate 1.0.199: 19 functions checked (#328, graph ranges; working tree over 527d379). Written by the main session from the auditor's report (the harness stopped the subagent writing files); re-checked after fix rounds 1 and 2.
> Build gate 1.0.200: 7 functions checked (#330, which way is good; working tree over e67bae8, before CI ran the tests named).
> Build gate 1.0.200, fix rounds 1 and 2 re-checked: the findings below and the rows they touch. CI on the round-1 tree compiled and passed 739 of 741 tests; CI on the round-2 tree (c4e8a86) passed 740 of 741, including every #330 test; the one failure is the known WholeScreen320Test.librarySearch (#349).
> Build gate 1.0.202: 3 functions checked in this ledger (#370, #371; working tree over 3589faf, before CI ran the tests named). 20 functions across body, analysis, photos and calendar-shell.
> Build gate 1.0.204: 2 functions checked (#334, CaloriesSheet and ReadinessSheet; working tree over 8a66dc5). CI on these files (draft PR #380) compiled and SheetGuardTest passed.
> Build gate 1.0.206: 3 functions checked in this ledger (#381 sheets kept on a turn; the pack's diffs over f35add9, before CI ran the tests named). 16 functions across analysis, calendar-shell and tests.
> Results: 17 Verified, 12 Read OK, 3 Defect, 2 Risk, 2 Improve, 1 Not checked.

`Verified` here names a test. A green release is what confirms it.

## Files

| File | Read in full |
| --- | --- |
| ui/GraphRange.kt | Yes |
| data/Analysis.kt | No (build gate: changed functions only) |
| ui/AnalysisScreen.kt | No (build gate: changed functions only) |
| ui/ChartViews.kt | No (build gate: changed functions only) |
| ui/Charts.kt | No (build gate: changed functions only) |
| ui/PinnedGraphs.kt | No (build gate: changed functions only) |
| ui/ReadinessTab.kt | No (build gate: changed functions only) |
| ui/ShareImages.kt | No (build gate: changed functions only) |
| ui/CaloriesCard.kt | No (build gate: changed functions only) |
| ui/ReadinessViews.kt | No (build gate: changed functions only) |
| ui/AnalysisTabs.kt | No (build gate: changed functions only) |

## Functions

| Function, class or concern | Check | Where | Result | Evidence | Issue |
| --- | --- | --- | --- | --- | --- |
| A tap picks a point against an old axis | Android lifecycle | Charts.kt:600, :613-614 | Defect | The pointerInput keys leave out period, xMin and xMax. With every value inside 3 months, switching 6 months to 3 months keeps series, lo and hi equal, so taps map to the old axis. Released by the owner's choice and filed | #364 |
| Analysis totals: the first bucket starts before the range | Logic | Analysis.kt:100-109 | Defect | Already there. Per year on 1 month is the whole year to date. The clipping fix was held back in round 2 | #363 |
| Analysis full-screen empty range | Logic | AnalysisScreen.kt:496-520 | Risk | Filed by the gate; not checked by the code-auditor | #363 |
| Bar width over a period | Logic | Charts.kt:427-436, :566-569; ShareImages.kt:126 | Verified | BarWidthTest.fourWeeklyBarsOnAYearAreNarrowerThanTheirSpacing, denseBarsAreAsNarrowAsTheClosestPair | #328 |
| WorkoutsTab range panel only when no set is in the range | Logic | AnalysisScreen.kt:318-322, :409-414 | Verified | AnalysisPanelTest.setsInTheRangeThatTotalZeroSayNothingToTotalNotNothingLogged; worked out off the main thread | #328 |
| DurationPerWorkout period and panel | Logic | AnalysisScreen.kt:541-621 | Read OK | Period passed inline and in full screen; panel only with an earlier timed workout. A first-bucket workout before from can show the panel under a non-zero total | #363 |
| Readiness weekly graph back to the first week | Logic | ReadinessTab.kt:41, :292-296 | Verified | ReadinessRangeTest.theWeeklyGraphReachesBackToTheFirstLoggedWeekOnAllTime, shortRangesStillCoverAtLeastFourWeeks | #328 |
| ReadinessTab range rule and empty panel | Logic | ReadinessTab.kt:174-221, :266, :287 | Read OK | App clock, rangeStartDay, period on every graph; not driven by a test | #328 |
| rangePeriod, rangeStartIso, rangeStartDay | Logic, Dates and time | GraphRange.kt:26-38 | Verified | GraphRangeTest | #328 |
| inPeriod | Logic | GraphRange.kt:41 | Verified | GraphRangeTest.inPeriodKeepsBothEndsAndNothingOutside | #328 |
| viewRange with a period | Logic | Charts.kt:443 | Verified | ChartViewportTest.aPeriodWiderThanTheDataSetsTheAxis, zoomIsAFractionOfThePeriod | #328 |
| graphAxisDays and the shared image's end labels | Logic | ShareImages.kt:118, :140-143, :340 | Verified | ShareGraphAxisTest | #328 |
| Analysis.totals reads the app's clock | Dates and time | Analysis.kt:105 | Verified | AnalysisRangeTest.totalsFollowTheAppsClockNotTheSystemOne | #328 |
| FullScreenChart resets zoom on a range change | Android lifecycle | ChartViews.kt:376, :387-393 | Verified | GraphRangeEmptyTest.fullScreenKeepsItsZoomUntilTheRangeChanges | #328 |
| GraphRangeEmpty | Project rules | ChartViews.kt:626-642 | Verified | GraphRangeEmptyTest.theEmptyRangeNamesTheLastLoggedDayAndOffersAllTime | #328 |
| ChartPeriod public | Build | GraphRange.kt:7 | Read OK | Needed by the public FitChart and GraphImage | #328 |
| FitChart and LinePlot pass the period | Logic | Charts.kt:381, :394, :407, :533 | Read OK | Trend and plot share one viewRange (the tap row above aside) | #328 |
| PinnedGraphCard | Dates and time | PinnedGraphs.kt:222-230, :295 | Read OK | Dates.today() in the cache key | #328 |
| RANGES' day counts are dead | Structure | BodyScreen.kt:87 | Improve | GraphRangeIndexTest guards RANGE_ALL == RANGES.lastIndex; the 30L to 0L values still mislead | #328 |
| Cause of All time stopping short | Logic | range path | Not checked | The Readiness cap and the full-screen zoom are fixed; no other limit found. Needs a phone with a multi-year import | #328 |
| chartKeyMode | Logic | Charts.kt:285 | Verified | ChartKeyModeTest.theModeFollowsWhichWayIsGood: higher, lower, DECREASE, INCREASE, plain and all-null rules | #330 |
| chartKeyMode infers the mode from one probe | Structure | Charts.kt:297, :316, :484 | Read OK | 1.0.202: the key's mode now comes with the rule (MoveRule.keyMode, from the def in measurementRule), so the body graph no longer depends on the probe for its key. Two parts remain, each its own row: bestPoint still probes (a Defect for a target of 0.5) and FitChart still accepts a rule without a key mode (Improve) | #370 |
| ChartKey: Closer/Further for a specific value, nothing for no colours | Project rules | Charts.kt:310-318 | Verified | ChartKeyModeTest.aSpecificValueKeySaysCloserAndFurther, aKeyWithNoColoursLeavesOutBetterAndWorse | #330 |
| ChartKey: arrows point down when down is good | Logic | Charts.kt:350-358 | Verified | The triangles and the new spoken words ("Better: lower", "Worse: higher") come from the same betterUp, so ChartKeyModeTest.theKeyNamesWhatIsBetterAndWorseWhenLowerIsGood and theKeyNamesWhatIsBetterAndWorseWhenHigherIsGood fail if it is wrong; GoalGraphTest asserts it on the real pane. The drawn direction itself is not compared | #330 |
| trendVerdict | Logic | Charts.kt:475 | Verified | TrendVerdictTest: down, default, plain, target, pace, flat | #330 |
| TrendReadout coloured by the graph's rule | Logic | Charts.kt:440, :514 | Read OK | Was the slope's sign. Same for higherIsBetter graphs; a rising pace trend is now red, which is right. Multi-series charts apply one rule to every series, as their points already did | #330 |
| FitChart keyMode parameter | Structure | Charts.kt:406-452 | Read OK | 1.0.202: removed (#370); its one user (BodyGraphPane) passes a MoveRule instead. grep of app/src finds no `keyMode =` argument left, and every other caller (Analysis, Readiness, Training, pinned) still gets the inferred mode | #330, #370 |
| ChartKey: symbols for bars and a specific value, spoken words | Android lifecycle | Charts.kt:316-330, :340 | Read OK | Fix round 1: the key draws the bar-top line on a bar chart and both triangles for a specific value, matching the plot. Each item merges into one node whose description is the fuller words, so TalkBack reads "Better: lower". ChartKeyModeTest.theKeyForABarChartStillNamesCloserAndFurther | #330 |
| MoveRule: the rule and its key mode as one value | Structure | Charts.kt:303-310 | Verified | Build gate 1.0.202. A class implementing `(Double, Double) -> Boolean?`, so every existing `better` parameter (LinePlot, TrendReadout, bestPoint) takes it unchanged; no equals, so BodyGraphPane remembers one instance. MoveRuleTest: its key mode for each goal and that invoking it gives measurementVerdict's answer | #370 |
| FitChart's key mode from the rule | Logic | Charts.kt:484 | Verified | Build gate 1.0.202. `(better as? MoveRule)?.keyMode ?: chartKeyMode(better)`; the keyMode parameter is gone and grep of app/src finds no `keyMode =` argument left, so every caller still compiles. GoalGraphTest.aSpecificValueKeyReadsCloserAndFurtherAndTheChangeIsCloser fails if the key fell back to the probe (UP for a target of 80) | #370 |
| bestPoint: no best star for a target of exactly 0.5 | Logic | Charts.kt:316-318, :887; Models.kt:428-432 | Defect | Build gate 1.0.202, this build. bestPoint still asks chartKeyMode(better), which probes better(1.0, 0.0). For a specific value of 0.5, 1 and 0 are both 0.5 away, and #371 now makes an equal distance null, so the probe reads NONE and bestPoint returns null. The key, from MoveRule.keyMode, is TARGET and still lists "Best". Trigger: a measurement with "A specific value" of 0.5 (a waist-to-height ratio's usual target), two or more values, Graph tab: the key shows Closer, Further and Best, and no point has a star. Before this build the probe gave false (UP), so the star showed. Fix: bestPoint takes the key mode, `(better as? MoveRule)?.keyMode ?: chartKeyMode(better)` (one helper used by both FitChart and bestPoint), and returns null only for NONE. Test: bestPoint(points, measurementRule(def(TARGET, 0.5), false)) is the point nearest 0.5; fails today | #371 |
| FitChart's `better` still takes any lambda | Structure | Charts.kt:436, :484 | Improve | Build gate 1.0.202, this build. The rule and its key travel together only when the caller passes a MoveRule: a plain lambda for a specific value is accepted and silently gets the probed key (Better/Worse over Closer/Further triangles), the case #370 set out to rule out. No caller does today (the others pass higherIsBetter, lowerIsBetter or noBetter). Make the parameter a MoveRule (with MoveRule constants for higher, lower and none), so a missing key mode is a compile error and the downcast goes | #370 |

## Build gate 1.0.204, #334 (typed values kept on a tap outside)

| Function, class or concern | Check | Where | Result | Evidence | Issue |
| --- | --- | --- | --- | --- | --- |
| CaloriesSheet: dirty | Data safety | CaloriesCard.kt:223, :239 | Read OK | The four fields in Intake.Kind order. Build gate 1.0.206: `typed` is now rememberSaveable(date) (row below) and still never re-filled, so Health Connect totals arriving after the first frame can't make an untouched sheet look unsaved; rememberDirty's start is saveable too, so a turn keeps both. Clear and Save close through write() | #334 |
| CaloriesSheet: typed intake kept on a turn | Android lifecycle | CaloriesCard.kt:223-237 | Verified | Build gate 1.0.206. listSaver of Strings: a "typed" marker, then name and text pairs. Restore walks i = 1, 3, ... below size - 1, so ["typed", K1, V1, K2, V2] gives both pairs and ["typed"] an empty map (the marker stops an empty map saving as null and being re-filled from the totals); an unknown kind name is skipped. Host flag is state.saved("caloriesSheet") (DayScreen.kt:139). SheetRotationTest.caloriesKeepTheTypedAmountWhenThePhoneTurns types 2400 in the first field (blank on the fixture, which logs no intake), turns, asserts it, taps outside and asserts it again | #381 |
| AnalysisGoalsTab: an open goal editor kept on a turn | Android lifecycle | AnalysisTabs.kt:98; GoalsTab.kt:191-194 | Read OK | Build gate 1.0.206. GoalSaver saves id, exerciseId, kind, target, sortOrder (Long, Long, Int, Double, Int: Bundle-safe, casts match ExerciseGoal) and null as an empty list, which listSaver saves as null and mutableStateSaver restores as null. The tab and addingGoal are saveable (AnalysisScreen.kt:66, :76), so the Goals tab and its editor come back. No test turns Analysis › Goals: the shared saver is driven through GoalsTab by SheetRotationTest.anExercisesGoalEditorStaysOpenWithItsTargetWhenThePhoneTurns | #381 |
| ReadinessSheet: dirty | Data safety | ReadinessViews.kt:257 | Read OK | `typed.toMap() != saved`: compared with what is stored, not with first sight, a different rule from rememberDirty but the same result here, since typed starts as a copy of saved and both survive rotation (#316). Ratings are whole steps, so exact Double equality holds | #334 |
| Stored times read the system clock | Dates and time | CaloriesCard.kt:230; ReadinessViews.kt:241 | Risk | Already there. Intake and check-in records take `LocalTime.now()`, not the app clock (Dates.clockSource), so a test on a fixed clock stores the real time of day and a clock-seam test can't cover them. Siblings: MedicationToday.kt:188, :280, :379 (LocalDateTime.now, LocalTime.now), MedicationExtras.kt:471 (LocalDate.now), WorkoutTools.kt:194. Fix: Dates.nowDateTime().toLocalTime() and Dates.todayDate() at each. Test: save CaloriesSheet under LongHistoryFixture.clock and assert the stored record's time is the fixture's. Size S | #383 |
