package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.*
import org.junit.Test

class PruebaAjustes {
    @Test fun restablecerSinPreferencias(){
        val p=mutablePreferencesOf()
        p.limpiarOpciones(false)
        p.limpiarOpciones(true)
        assertTrue(p.asMap().isEmpty())
    }
    @Test fun intervalosValidos(){
        val p=mutablePreferencesOf()
        assertEquals(7200000L,p.intervaloMs())
        for(m in listOf(30,60,120,180,240)){
            p[minutosDescanso]=m
            assertEquals(m*60000L,p.intervaloMs())
        }
        p[minutosDescanso]=0
        assertEquals(7200000L,p.intervaloMs())
    }
    @Test fun restablecerRespetaPerfil(){
        val p=mutablePreferencesOf(perfil to "perfil",fechaPerfil to 1L,modoSimulado to true,volumenAlarma to 30,tipoSonido to 2,minutosDescanso to 30)
        p.limpiarOpciones(false)
        assertEquals("perfil",p[perfil])
        assertEquals(1L,p[fechaPerfil])
        assertNull(p[modoSimulado])
        assertEquals(80,p.volumen())
        assertEquals(0,p.sonido())
        assertEquals(7200000L,p.intervaloMs())
    }
    @Test fun borrarSoloCalibracion(){
        val p=mutablePreferencesOf(perfil to "perfil",fechaPerfil to 1L,ofertaMostrada to true,volumenAlarma to 40,claveGps to false)
        p.limpiarOpciones(true)
        assertNull(p[perfil])
        assertNull(p[fechaPerfil])
        assertNull(p[ofertaMostrada])
        assertEquals(40,p.volumen())
        assertEquals(false,p[claveGps])
    }
}
