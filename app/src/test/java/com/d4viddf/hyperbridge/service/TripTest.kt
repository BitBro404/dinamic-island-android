package com.d4viddf.hyperbridge.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTest {
    private val maps = "com.google.android.apps.maps"

    @Test
    fun onlyARouteOfMapsIsARoute() {
        assertTrue(Trip.isRoute(maps, "navigation", isOngoing = true))
        assertTrue(Trip.isRoute(maps, null, isOngoing = true))
        assertTrue(Trip.isRoute("com.example", "navigation", isOngoing = false))
        listOf(null, "social", "recommendation").forEach { assertFalse("$it", Trip.isRoute(maps, it, isOngoing = false)) }
        assertFalse(Trip.isRoute("com.example", null, isOngoing = true))
    }

    @Test
    fun readsWhenItComes() {
        mapOf(
            "Tu pedido va en camino. Llega en 12 min" to "12 min", "Tu conductor llega en 4 min. Placa ABC123" to "4 min",
            "4 min\nTu conductor va en camino" to "4 min", "Entrega en 15 - 20 minutos" to "15-20 min", "Llega en 1 h 5 min" to "1 h 5 min",
            "Llegará en 1 hora y 10 minutos" to "1 h 10 min", "Faltan 2 horas" to "2 h", "Tu pedido llega a las 8:40" to "8:40",
            "Your driver is 3 min away" to "3 min", "Arriving at 20:15" to "20:15"
        ).forEach { (text, arrival) -> assertEquals(text, arrival, Trip.arrival(text)) }
    }

    @Test
    fun whatIsNotComingHasNoArrival() {
        listOf(
            "", "Tu pedido va en camino", "Oferta por 30 min", "Entrega gratis por 30 min", "Tu conductor llegó. Espera 5 min", "Tu pedido llegó hace 5 min",
            "Pedido entregado en 20 min", "Reunión a las 8:40", "Calificaste 5 estrellas"
        ).forEach { assertNull(it, Trip.arrival(it)) }
    }
}
