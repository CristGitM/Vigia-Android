package com.example.viga10

import com.example.viga10.model.leerPerfil
import com.example.viga10.navegacion.rutaVigia
import org.junit.Assert.*
import org.junit.Test

class PruebaRefactorizacion {
    @Test fun conservaIdentificadorEnInforme(){
        assertEquals("Informe/abc-123",rutaVigia("Informe","abc-123"))
    }
    @Test fun navegarSinViaje(){
        assertEquals("Camara",rutaVigia("Cámara",""))
        assertEquals("Historial",rutaVigia("Historial","anterior"))
    }
    @Test fun conservaOrdenDeCalibracion(){
        assertEquals(listOf(.71f,.68f,.19f,.23f),leerPerfil("0.71,0.68,0.19,0.23"))
    }
    @Test fun descartaPerfilDañado(){
        for(texto in listOf(null,"","0.7","x,0.7,0.2,0.2","NaN,0.7,0.2,0.2","0.7,0.6,-1,0.2"))
            assertEquals(listOf(.7f,.7f,.2f,.2f),leerPerfil(texto))
    }
}
