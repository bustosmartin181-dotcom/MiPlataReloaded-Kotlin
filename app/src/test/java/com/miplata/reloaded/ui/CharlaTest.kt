package com.miplata.reloaded.ui

import org.junit.Assert.*
import org.junit.Test

class CharlaTest {
    private fun e(t: String) = Charla.entender(t)

    @Test fun gastoSimple() {
        val g = e("Gasté 5000 en súper") as Intencion.Gasto
        assertEquals(5000.0, g.monto, 0.001); assertEquals("Súper", g.nota); assertEquals("Súper", g.categoria); assertFalse(g.efectivo)
    }
    @Test fun gastoConMilesYEfectivo() {
        val g = e("pagué 12.500 de nafta en efectivo") as Intencion.Gasto
        assertEquals(12500.0, g.monto, 0.001); assertEquals("Nafta", g.nota); assertEquals("Transporte", g.categoria); assertTrue(g.efectivo)
    }
    @Test fun gastoDictadoConMil() {
        val g = e("almuerzo 6 mil") as Intencion.Gasto
        assertEquals(6000.0, g.monto, 0.001); assertEquals("Comida", g.categoria)
    }
    @Test fun soloNumeroEsGasto() { assertEquals(2800.0, (e("2800 negocio Telma") as Intencion.Gasto).monto, 0.001) }
    @Test fun entrada() {
        val x = e("me entraron 20000 de Gustavo") as Intencion.Entrada
        assertEquals(20000.0, x.monto, 0.001); assertTrue(x.nota.contains("Gustavo"))
    }
    @Test fun meDeben() {
        val x = e("Me deben 8000 de facturas") as Intencion.MeDeben
        assertEquals(8000.0, x.monto, 0.001); assertEquals("Facturas", x.nota)
        assertTrue(e("le presté 3000 a Juan") is Intencion.MeDeben)
    }
    @Test fun preguntas() {
        assertEquals(Intencion.Queda, e("¿Cuánto me queda?"))
        assertEquals(Intencion.Queda, e("como voy"))
        assertEquals(Intencion.Manana, e("¿y mañana?"))
    }
    @Test fun lugares() {
        assertEquals(Intencion.Ir(Lugar.PLAN), e("mostrame el plan"))
        assertEquals(Intencion.Ir(Lugar.CUENTAS), e("mis cuentas"))
        assertEquals(Intencion.Ir(Lugar.MEDEBEN), e("quién me debe"))
        assertEquals(Intencion.Ir(Lugar.FONDO), e("el fondo de ahorro"))
        assertEquals(Intencion.Ir(Lugar.MAS), e("abrí los ajustes"))
    }
    @Test fun otros() {
        assertEquals(Intencion.Deshacer, e("deshacé lo último"))
        assertEquals(Intencion.Tema("oscuro"), e("poné modo oscuro"))
        assertEquals(Intencion.Ayuda, e("hola"))
        assertTrue(e("conviene comprar dólares?") is Intencion.Otra)
    }
}
