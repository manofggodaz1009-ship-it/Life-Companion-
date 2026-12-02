package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.localization.AppLanguage
import com.example.localization.BrandingConstants
import com.example.localization.stringsFor
import com.example.security.CryptoManager
import com.example.tools.CalcResult
import com.example.tools.MathExpressionParser
import com.example.tools.ToolRegistry
import com.example.voice.VoiceActionResult
import com.example.voice.VoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun verifyAppBrandingAndAll8Languages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Life Companion", appName)
        assertEquals("ANTONY DANIEL", BrandingConstants.OWNER_NAME)
        assertEquals(
            "கிறிஸ்துவுக்குள் நம்பிக்கையான வாழ்க்கை மினிஸ்ட்ரீஸ்",
            BrandingConstants.MINISTRY_TAMIL
        )
        assertEquals("Faithful Life in Christ Ministries", BrandingConstants.MINISTRY_ENGLISH)
        assertEquals(8, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val pack = stringsFor(lang)
            assertTrue(pack.tabHome.isNotBlank())
            assertTrue(pack.tabTools.isNotBlank())
            assertTrue(pack.tabProfile.isNotBlank())
        }
    }

    @Test
    fun verifyPbkdf2HashingAndE2eeAesGcmRoundtrip() {
        val salt = CryptoManager.generateSaltBase64()
        val hash = CryptoManager.hashSecret("1234", salt)
        assertTrue(CryptoManager.verifySecret("1234", salt, hash))
        assertFalse(CryptoManager.verifySecret("9999", salt, hash))

        val syncKey = CryptoManager.deriveAesKeyFromPassphrase("StrongPassphrase#1", salt)
        val (vIv, vCipher) = CryptoManager.createSyncKeyVerifier(syncKey)
        assertTrue(CryptoManager.verifySyncKey(syncKey, vIv, vCipher))

        val secretJson = """{"title":"Ministry Tithe","amount":5000}"""
        val encrypted = CryptoManager.encryptForE2ee(secretJson, syncKey, "uid:FINANCE:doc1")
        assertFalse(encrypted.ciphertextBase64.contains("Ministry"))
        val decrypted = CryptoManager.decryptForE2ee(
            ivBase64 = encrypted.ivBase64,
            ciphertextBase64 = encrypted.ciphertextBase64,
            key = syncKey,
            associatedData = "uid:FINANCE:doc1",
            expectedChecksumSha256 = encrypted.checksumSha256
        )
        assertEquals(secretJson, decrypted)
    }

    @Test
    fun verifyMathParserAndVoiceCommands() {
        val r1 = MathExpressionParser.evaluate("1000 × 10%") as CalcResult.Success
        assertEquals("100", r1.formatted)

        val r2 = MathExpressionParser.evaluate("1000 + 10%") as CalcResult.Success
        assertEquals("1100", r2.formatted)

        val r3 = MathExpressionParser.evaluate("1000 - 10%") as CalcResult.Success
        assertEquals("900", r3.formatted)

        val r4 = MathExpressionParser.evaluate("1000 ÷ 10%") as CalcResult.Success
        assertEquals("10000", r4.formatted)

        val r5 = MathExpressionParser.evaluate("25000 × 18%") as CalcResult.Success
        assertEquals("4500", r5.formatted)

        val r6 = MathExpressionParser.evaluate("(1000 + 500) × 10%") as CalcResult.Success
        assertEquals("150", r6.formatted)

        val currencyVoice = VoiceCommandParser.parse("Open the currency converter") { ToolRegistry.matchVoiceQuery(it) }
        assertTrue(currencyVoice is VoiceActionResult.OpenTool && currencyVoice.toolId == 25)

        val reminderVoice = VoiceCommandParser.parse("Set a reminder for 5 PM") { ToolRegistry.matchVoiceQuery(it) }
        assertTrue(reminderVoice is VoiceActionResult.CreateReminder)
    }
}
