package com.d4viddf.hyperbridge.service.transfer

import com.d4viddf.hyperbridge.service.transfer.FileTransfer.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTransferTest {
    @Test
    fun onlyTheTransferChannelsOfEachAppCount() {
        listOf(
            "com.android.bluetooth" to "opp_notification_channel", "com.miui.mishare.connectivity" to "mishare_files_notification",
            "com.miui.mishare.connectivity" to "mishare_files_notification_low_priority",
            "com.google.android.gms" to "nearby_sharing_file", "com.google.android.gms" to "nearby_sharing_alert"
        ).forEach { (app, channel) -> assertTrue("$app $channel", FileTransfer.isTransfer(app, channel)) }
        listOf(
            "com.google.android.gms" to "nearby_sharing_privacy", "com.google.android.gms" to null,
            "com.miui.mishare.connectivity" to "MiShare", "com.whatsapp" to "nearby_sharing_file"
        ).forEach { (app, channel) -> assertFalse("$app $channel", FileTransfer.isTransfer(app, channel)) }
    }

    @Test
    fun tellsHowItEnded() {
        mapOf(
            "Archivo recibido" to State.DONE, "Foto.jpg enviada" to State.DONE, "1 successful, 0 unsuccessful" to State.DONE,
            "3 correctos, 0 fallidos" to State.DONE, "0 successful, 1 unsuccessful" to State.FAILED, "0 successful, 10 unsuccessful" to State.FAILED,
            "No se ha enviado el archivo" to State.FAILED, "File a.jpg not received" to State.FAILED, "Transferencia cancelada" to State.FAILED,
            "Ana quiere compartir Foto.jpg" to State.WAITING, "Archivo entrante" to State.WAITING
        ).forEach { (text, state) -> assertEquals(text, state, FileTransfer.state(text, isMoving = false)) }
        assertEquals("what moves has not ended", State.RUNNING, FileTransfer.state("2 de 5 archivos enviados", isMoving = true))
    }

    @Test
    fun tellsWhereItGoes() {
        listOf("Recibiendo Foto.jpg", "Ana quiere enviar Foto.jpg", "Incoming file").forEach { assertEquals(it, "Download", FileTransfer.icon(it)) }
        listOf("Enviando Foto.jpg", "Sending a.jpg", "Envío de Foto.jpg").forEach { assertEquals(it, "Upload", FileTransfer.icon(it)) }
        assertEquals("Share", FileTransfer.icon("Foto.jpg"))
    }
}
