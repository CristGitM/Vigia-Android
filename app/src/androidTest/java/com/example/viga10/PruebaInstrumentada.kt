package com.example.viga10

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*


@RunWith(AndroidJUnit4::class)
class PruebaInstrumentada {
    @Test
    fun usarContextoAplicacion() {
        // Contexto de la aplicación en prueba.
        val contextoAplicacion = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.viga10", contextoAplicacion.packageName)
    }
}