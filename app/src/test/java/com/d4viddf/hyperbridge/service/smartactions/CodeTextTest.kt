package com.d4viddf.hyperbridge.service.smartactions

import com.d4viddf.hyperbridge.models.SmartActionsConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class CodeTextTest {
    private val on = SmartActionsConfig(enabled = true)
    private val sms = "Tu código de verificación es 482 913"

    private fun resolve(text: String, config: SmartActionsConfig = on, locked: Boolean = false) =
        CodeText.resolve("Banco", text, "Banco\n$text", config, locked, "Código")

    @Test
    fun showsTheCodeInThePill() = assertEquals(CodeText("Banco", sms, "482913"), resolve(sms))

    @Test
    fun hiddenCodeNeverReachesThePill() =
        assertEquals("Código", resolve(sms, on.copy(hideOtpCode = true)).pill)

    @Test
    fun lockedPhoneShowsNoSourceText() =
        assertEquals(CodeText("Código", "", "Código"), resolve(sms, locked = true))

    @Test
    fun otherNotificationsAreUntouched() {
        val plain = "Nos vemos a las 1830"
        assertEquals(CodeText("Banco", plain, null), resolve(plain, locked = true))
        assertEquals(null, resolve("Mira https://example.com").pill)
        assertEquals(null, resolve(sms, SmartActionsConfig()).pill)
        assertEquals(null, resolve(sms, on.copy(otp = false)).pill)
    }
}
