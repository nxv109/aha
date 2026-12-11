package com.aha.wealth.presentation.asset.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class GoalStepTest {
    private val step =
        GoalStep(
            listOf(
                GoalChoice("emergency", "Quỹ khẩn cấp", BigDecimal("50000000"), BigDecimal("200000000")),
                GoalChoice("car", "Mua xe", BigDecimal.ZERO, BigDecimal("500000000")),
            ),
        )

    @Test
    fun aPickedGoalTakesAWholePercentWorthItsShareOfTheValue() {
        val picked = step.toggle("emergency").type("emergency", "60")

        assertEquals(mapOf("emergency" to 60), picked.percents)
        assertEquals(60, picked.total)
        assertEquals(BigDecimal("120000000"), picked.amountOf("emergency", BigDecimal("200000000")))
        assertNull(picked.amountOf("car", BigDecimal("200000000")))
        assertTrue(picked.canContinue)
    }

    @Test
    fun moreThanOneHundredInAllBlocksContinuing() {
        val over =
            step
                .toggle("emergency")
                .type("emergency", "60")
                .toggle("car")
                .type("car", "50")

        assertEquals(110, over.total)
        assertTrue(over.over)
        assertFalse(over.canContinue)
    }

    @Test
    fun aPickedGoalLeftEmptyIsReportedOnlyOnceContinueIsTried() {
        val empty = step.toggle("car")

        assertEquals(emptySet<String>(), empty.missing)
        assertEquals(setOf("car"), empty.attempt().missing)
        assertFalse(empty.canContinue)
        assertEquals(setOf("car"), empty.attempt().type("car", "0").missing)
        assertEquals(emptySet<String>(), empty.attempt().type("car", "40").missing)
    }

    @Test
    fun unpickingAGoalDropsItsShareAndSkippingDropsThemAll() {
        val two =
            step
                .toggle("emergency")
                .type("emergency", "60")
                .toggle("car")
                .type("car", "30")

        assertEquals(mapOf("car" to 30), two.toggle("emergency").percents)
        assertEquals(emptyMap<String, Int>(), two.skip().percents)
    }

    @Test
    fun onlyDigitsUpToThreeAreKept() {
        assertEquals("100", step.toggle("car").type("car", "1a00x5").picked["car"])
    }
}
