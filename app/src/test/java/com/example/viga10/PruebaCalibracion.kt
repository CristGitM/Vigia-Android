package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import org.junit.Assert.*
import org.junit.Test

class PruebaCalibracion {
    @Test fun cuentaAbiertos(){
        assertEquals(3L,segundosRestantes("Abiertos",0))
        assertEquals(3L,segundosRestantes("Abiertos",PAUSA_GUIA))
        assertEquals(2L,segundosRestantes("Abiertos",PAUSA_GUIA+1000))
        assertEquals(1L,segundosRestantes("Abiertos",PAUSA_GUIA+2999))
        assertEquals(0L,segundosRestantes("Abiertos",PAUSA_GUIA+3000))
    }
    @Test fun cuentaCerrados(){
        assertEquals(2L,segundosRestantes("Cerrados",0))
        assertEquals(1L,segundosRestantes("Cerrados",PAUSA_GUIA+1000))
        assertEquals(0L,segundosRestantes("Cerrados",PAUSA_GUIA+2000))
    }
}
