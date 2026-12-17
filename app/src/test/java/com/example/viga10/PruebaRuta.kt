package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.*
import org.junit.Test

class PruebaRuta {
    @Test fun cortaElTrazoAlPerderGps(){
        val puntos=listOf(0L,5000L,25000L,26000L,50000L).map{PuntoUbicacion(idViaje="v",tiempo=it,latitud=0.0,longitud=0.0)}
        assertEquals(listOf(0..1,2..3,4..4),tramosGps(puntos))
        assertTrue(tramosGps(emptyList()).isEmpty())
    }
    @Test fun conservaCoordenadasNuevasYLimitaRecientes(){
        val destino=Lugar("Ilo",-17.64,-71.34)
        val lista=recientesNuevos(listOf(Lugar("ILO"))+(1..8).map{Lugar(it.toString())},null,destino)
        assertEquals(6,lista.size)
        assertEquals(destino,lista.first())
        assertEquals("1",lista[1].nombre)
    }
}
