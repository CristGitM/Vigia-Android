package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.*
import org.junit.Test

class PruebaDeteccion {
    private val a=AnalizadorSomnolencia()
    private val cerrados=Ojos(.9f,.9f)
    private val abiertos=Ojos(.1f,.1f)
    private fun muestra(t:Long, ojos:Ojos?=cerrados)=a.actualizar(t,ojos,Ajustes())

    @Test fun parpadeo() {
        muestra(0)
        assertTrue(muestra(150,abiertos).parpadeo)
        assertFalse(muestra(200,abiertos).parpadeo)
    }
    @Test fun guino() {
        for(t in 0L..2500 step 100) assertFalse(muestra(t,Ojos(.1f,.9f)).cerrado)
    }
    @Test fun alarmaYApagado(){
        for(t in 0L..1400 step 100) assertFalse(muestra(t).alarma)
        assertTrue(muestra(1500).alarma)
        for(t in 1600L..3500 step 100) assertTrue(muestra(t,abiertos).alarma)
        assertFalse(muestra(3600,abiertos).alarma)
    }
    @Test fun perdidaReiniciaApagado(){
        for(t in 0L..1600 step 100) muestra(t)
        for(t in 1700L..3500 step 100) muestra(t,abiertos)
        muestra(3600,null)
        assertTrue(muestra(3800,abiertos).alarma)
    }
    @Test fun interrumpido(){
        for(t in 0L..1000 step 100) muestra(t)
        assertEquals(0L,muestra(1600).duracion)
        muestra(1700,null)
        assertEquals(0L,muestra(1800).duracion)
    }
    @Test fun calibracion(){
        val o=List(12){abiertos to Ojos(.35f,.32f)}
        val c=List(12){cerrados to Ojos(.1f,.11f)}
        assertNull(calibrar(o,o))
        assertNull(calibrar(o,c.take(2)))
        assertEquals(.58f,calibrar(o,c)!!.first(),.001f)
    }
    @Test fun deteccionGeometrica(){
        assertTrue(a.actualizar(0,abiertos,Ajustes(true,.2f,.2f)).cerrado)
    }
}
