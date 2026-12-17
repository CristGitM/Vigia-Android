package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.assertEquals
import org.junit.Test

class PruebaFondoInicio {
    @Test fun fondosSegunHoraLocal() {
        val esperado = listOf(3,3,3,3,3,0,0,0,0,1,1,1,1,1,1,1,1,2,2,3,3,3,3,3)
        assertEquals(esperado, (0..23).map(::escena))
    }
}
