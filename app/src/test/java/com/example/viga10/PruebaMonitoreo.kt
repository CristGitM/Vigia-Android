package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.*
import org.junit.Test

class PruebaMonitoreo {
    private val detector=AnalizadorSomnolencia()
    private fun muestra(ms:Long)=detector.actualizar(ms,Ojos(.91f,.93f),Ajustes())

    @Test fun estadosDeViaje(){
        assertEquals(EstadoViaje.CAMARA,estadoViaje(Lectura(),false,true))
        assertEquals(EstadoViaje.CONDUCCION,estadoViaje(Lectura(),false,false))
        assertEquals(EstadoViaje.SIN_ROSTRO,estadoViaje(Lectura(),true,false))
        muestra(0);muestra(500)
        assertEquals(EstadoViaje.AVISO,estadoViaje(muestra(1000),false,false))
        assertEquals(EstadoViaje.ALARMA,estadoViaje(muestra(1500),true,false))
    }

    @Test fun reinicioSinAbrirOjosPermiteNuevaAlarma(){
        for(t in 0L..1500 step 100) muestra(t)
        assertTrue(muestra(1600).alarma)
        assertFalse(detector.reiniciar().alarma)
        for(t in 1700L..3100 step 100) assertFalse(muestra(t).alarma)
        assertTrue(muestra(3200).alarma)
    }
}
