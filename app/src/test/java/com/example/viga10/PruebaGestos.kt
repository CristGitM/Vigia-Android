package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*
import org.junit.Assert.*
import org.junit.Test

class PruebaGestos{
    @Test fun identificaGuinos(){
        val s=Ajustes()
        assertEquals(Gesto.AUSENTE,gestoActual(null,s,false))
        assertEquals(Gesto.IZQUIERDO,gestoActual(Ojos(.9f,.1f),s,false))
        assertEquals(Gesto.DERECHO,gestoActual(Ojos(.1f,.9f),s,false))
        assertEquals(Gesto.ABIERTOS,gestoActual(Ojos(.1f,.1f),s,false))
        assertEquals(Gesto.AMBOS,gestoActual(Ojos(.9f,.9f),s,false))
        assertEquals(Gesto.ALARMA,gestoActual(Ojos(.9f,.9f),s,true))
    }
    @Test fun respetaGeometria(){
        val s=Ajustes(true,.16f,.22f)
        assertEquals(Gesto.DERECHO,gestoActual(Ojos(.19f,.19f),s,false))
    }
    @Test fun cuentaSoloUnaAlarmaPorActivacion(){
        val a=Lectura(alarma=true)
        val b=Lectura()
        val c=ConteoPrueba().registrar(b,a).registrar(a,a).registrar(a,b).registrar(b,Lectura(parpadeo=true))
        assertEquals(ConteoPrueba(1,1),c)
        assertEquals(2,c.registrar(b,a).alarmas)
    }
}
