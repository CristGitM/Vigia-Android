package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.*
import org.junit.Test

class PruebaExtremos {
    private val viaje=Viaje(inicioReloj=100000L,transcurrido=60000L,estado="COMPLETED",destino="Plan")
    private fun resumen(vararg tiempos:Long):ResumenViaje {
        val puntos=tiempos.map{PuntoUbicacion(idViaje=viaje.id,tiempo=it,latitud=-17.64,longitud=-71.34)}
        return ResumenViaje(viaje,DatosInforme(puntos,emptyList(),emptyList()))
    }
    @Test fun diferenciaPlanYRecorrido(){
        val r=resumen(101000,120000,161000)
        assertEquals(101000L,r.origenGps?.tiempo)
        assertEquals(161000L,r.destinoGps?.tiempo)
        assertEquals("Plan",r.viaje.destino)
    }
    @Test fun ignoraPosicionesAlejadasDeLosExtremos(){
        val r=resumen(111000,149999)
        assertNull(r.origenGps)
        assertNull(r.destinoGps)
    }
    @Test fun sinGpsNoInventaDestino(){
        assertTrue(resumen().extremos.isEmpty())
        assertNull(resumen(100000).destinoGps)
    }
    @Test fun admiteUltimoPuntoRecienteSiFallaLecturaFinal(){
        assertEquals(155000L,resumen(155000).destinoGps?.tiempo)
    }
}
