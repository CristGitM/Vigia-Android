package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*
import org.junit.Assert.*
import org.junit.Test

class PruebaHistorial {
    @Test fun nombreOpcional(){
        val viaje=Viaje(origen="Centro",destino="Puerto")
        assertEquals("Centro → Puerto",viaje.tituloHistorial())
        assertEquals("Mi turno",viaje.copy(nombre="Mi turno").tituloHistorial())
        assertEquals("Centro → Puerto",viaje.copy(nombre="   ").tituloHistorial())
    }
    @Test fun alarmasReales(){
        val real=RegistroViaje(Viaje(),2,true)
        val demo=real.copy(viaje=Viaje(simulacion=true))
        assertTrue(real.coincide(FiltroViaje.ALARMAS))
        assertFalse(demo.coincide(FiltroViaje.ALARMAS))
        assertTrue(demo.coincide(FiltroViaje.SIMULACION))
        assertTrue(demo.coincide(FiltroViaje.TODOS))
        assertFalse(real.copy(alarmas=0).coincide(FiltroViaje.ALARMAS))
    }
}
