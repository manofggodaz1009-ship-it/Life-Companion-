package com.example

import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.tools.CalcResult
import com.example.tools.MathExpressionParser
import com.example.tools.ToolRegistry
import com.example.voice.VoiceActionResult
import com.example.voice.VoiceCommandParser
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun advancedCalculator_percentageAndScientificExpressions() {
        assertEquals("100", (MathExpressionParser.evaluate("1000 × 10%") as CalcResult.Success).formatted)
        assertEquals("1100", (MathExpressionParser.evaluate("1000 + 10%") as CalcResult.Success).formatted)
        assertEquals("900", (MathExpressionParser.evaluate("1000 - 10%") as CalcResult.Success).formatted)
        assertEquals("10000", (MathExpressionParser.evaluate("1000 ÷ 10%") as CalcResult.Success).formatted)
        assertEquals("4500", (MathExpressionParser.evaluate("25000 × 18%") as CalcResult.Success).formatted)
        assertEquals("150", (MathExpressionParser.evaluate("(1000 + 500) × 10%") as CalcResult.Success).formatted)
        assertEquals("120", (MathExpressionParser.evaluate("5!") as CalcResult.Success).formatted)
        assertEquals("12", (MathExpressionParser.evaluate("√144") as CalcResult.Success).formatted)
        assertEquals("1024", (MathExpressionParser.evaluate("2^10") as CalcResult.Success).formatted)

        val divZero = MathExpressionParser.evaluate("100 / 0")
        assertTrue(divZero is CalcResult.Error && divZero.isDivisionByZero)
    }

    @Test
    fun toolRegistry_containsAll185ToolsIncludingAnalyticsAndSecurityCenter() {
        assertTrue(ToolRegistry.allTools.size >= 185)
        for (id in 0..184) {
            assertNotNull("Missing tool $id", ToolRegistry.byId(id))
        }
        assertEquals("E-Book Library (Public & Private)", ToolRegistry.byId(178)?.title)
        assertEquals("Daily Faith & Prayer Journal", ToolRegistry.byId(179)?.title)
        assertEquals("Pomodoro Focus Studio", ToolRegistry.byId(180)?.title)
        assertEquals("Voice Memo Audio Studio", ToolRegistry.byId(181)?.title)
        assertEquals("Tithe & Loan Comparator", ToolRegistry.byId(182)?.title)
        assertEquals("Life Analytics & Insights Studio", ToolRegistry.byId(183)?.title)
        assertEquals("Hardware Biometric & Security Center", ToolRegistry.byId(184)?.title)
    }

    @Test
    fun googleSignInAndEBooks8LanguageLocalization() {
        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            assertTrue("Empty signInWithGoogle for $lang", s.signInWithGoogle.isNotBlank())
            assertTrue("Empty tabEBooks for $lang", s.tabEBooks.isNotBlank())
            assertTrue("Empty publicVisibility for $lang", s.publicVisibility.isNotBlank())
            assertTrue("Empty privateVisibility for $lang", s.privateVisibility.isNotBlank())
            assertTrue("Empty biometricUnlock for $lang", s.biometricUnlock.isNotBlank())
        }
    }

    @Test
    fun voiceCommandParser_parsesActionsWithoutAccessibility() {
        val taskRes = VoiceCommandParser.parse("Add task prepare sermon") { ToolRegistry.matchVoiceQuery(it) }
        assertTrue(taskRes is VoiceActionResult.CreateTask)

        val calcRes = VoiceCommandParser.parse("Calculate 25000 * 18%") { ToolRegistry.matchVoiceQuery(it) }
        assertTrue(calcRes is VoiceActionResult.ShowCalculation && calcRes.result == "4500")
    }
}
