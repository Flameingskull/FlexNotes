package com.fitlens.companion.ui

import androidx.compose.runtime.saveable.SaverScope
import com.fitlens.companion.data.ExerciseGoal
import com.fitlens.companion.data.GoalKinds
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Test

/** An open goal editor's goal survives a phone turn whole (#381): [GoalSaver] keeps every field of [ExerciseGoal]. */
class GoalSaverTest {

    private val scope = object : SaverScope {
        override fun canBeSaved(value: Any): Boolean = true
    }

    @Test
    fun goalSaverKeepsEveryFieldOfAGoal() {
        val goal = ExerciseGoal(7L, 3L, GoalKinds.E1RM, 142.5, 4)
        val saved = with(GoalSaver) { scope.save(goal) }
        assertEquals(true, saved != null)
        assertEquals(goal, GoalSaver.restore(saved!!))
        val fields = ExerciseGoal::class.java.declaredFields.count { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }
        assertEquals("Update GoalSaver when ExerciseGoal changes", 5, fields)
    }

    @Test
    fun goalSaverKeepsNoGoalAsNothing() {
        val saved = with(GoalSaver) { scope.save(null) }
        assertEquals(null, saved?.let { GoalSaver.restore(it) })
    }
}
