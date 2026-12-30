package com.d4viddf.hyperbridge.service.pclink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PcLinkTest {
    private fun kde(text: String, channel: String = "persistent") =
        PcLinkNotice.computers("org.kde.kdeconnect_tp", channel, "", text)

    private fun windows(text: String) = PcLinkNotice.computers("com.microsoft.appmanager", "any", "", text)

    @Test
    fun readsKdeConnectInAnyLanguage() {
        assertEquals(setOf("laptop"), kde("Conectado a: laptop"))
        assertEquals(setOf("laptop", "torre"), kde("Connecté à : laptop, torre"))
        assertEquals(setOf("laptop"), kde("已连接到：laptop"))
        assertEquals(emptySet<String>(), kde("No hay ningún dispositivo conectado"))
        assertNull(kde("Recibiendo: foto.jpg", channel = "filetransfer"))
    }

    @Test
    fun readsOtherAppsByTheirText() {
        assertEquals(setOf("DESKTOP-1"), windows("Connected to DESKTOP-1."))
        assertEquals(setOf("DESKTOP-1"), windows("Conectado a DESKTOP-1"))
        listOf("Not connected to a PC", "No conectado a un PC", "No está conectado a un PC", "Disconnected to PC", "3 fotos nuevas")
            .forEach { assertNull(it, windows(it)) }
        assertNull(PcLinkNotice.computers("com.chat", "persistent", "", "Connected to: laptop"))
    }

    @Test
    fun announcesEachComputerOnceUntilHalfAnHourPasses() {
        val announcements = PcLinkAnnouncements()
        val minute = 60_000L
        assertEquals(listOf("laptop"), announcements.onStatus("kde", setOf("laptop"), 0))
        assertEquals(listOf("torre"), announcements.onStatus("kde", setOf("laptop", "torre"), minute))
        announcements.onStatus("kde", emptySet(), 2 * minute)
        assertEquals(emptyList<String>(), announcements.onStatus("kde", setOf("laptop"), 3 * minute))
        assertEquals(emptyList<String>(), announcements.onStatus("kde", setOf("laptop"), 60 * minute))
        announcements.onStatus("kde", emptySet(), 61 * minute)
        assertEquals(listOf("laptop"), announcements.onStatus("kde", setOf("laptop"), 62 * minute))
    }
}
