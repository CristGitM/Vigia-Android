package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.*
import org.junit.Test

class PruebaInforme {
    private val viaje=Viaje(transcurrido=60000,supervisado=55000,metros=500.0,estado="COMPLETED")
    private fun alerta(tipo:String,ms:Long)=Alerta(idViaje=viaje.id,tiempo=ms,duracion=1800,nivel=tipo,latitud=-17.64,longitud=-71.34,velocidad=30f)
    @Test fun mantieneNumerosConGpsAusente(){
        val eventos=listOf(alarmaSinGps(),alerta("Reinicio",2000),alerta("Aviso",3000),alerta("Alarma",4000))
        val resumen=ResumenViaje(viaje,DatosInforme(emptyList(),eventos.reversed(),emptyList()))
        assertEquals(2,resumen.alarmas)
        assertEquals(1,resumen.reinicios)
        assertEquals(1,resumen.avisos)
        assertEquals(2,resumen.ubicados.last().numero)
        assertFalse(resumen.eventos.first().localizado)
        assertEquals("—",resumen.promedio)
    }
    private fun alarmaSinGps()=alerta("Alarma",1000).copy(latitud=null,longitud=null)
    @Test fun falsasNoEliminanRegistros(){
        val datos=DatosInforme(emptyList(),listOf(alarmaSinGps().copy(evaluacion="No"),alerta("Alarma",5000).copy(evaluacion="No sé")),emptyList())
        val r=ResumenViaje(viaje,datos)
        assertEquals("1",r.estadisticas.last().second)
        assertEquals(2,r.alarmas)
        assertEquals(91L,r.cobertura)
    }
}
