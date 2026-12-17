package com.example.viga10.data

import com.example.viga10.model.*
import com.example.viga10.*

import com.example.viga10.*
import kotlinx.coroutines.flow.*

sealed interface Historial {
    data object Cargando:Historial
    data object Fallido:Historial
    data class Listo(val viajes:List<Viaje>):Historial
}

class RepositorioViajes(private val dao: ViajesDao) {
    fun registros()=dao.registros()
    suspend fun renombrar(id:String,nombre:String){
        val limpio=nombre.trim()
        require(limpio.length<=48)
        check(dao.renombrar(id,limpio.ifBlank{null})==1)
    }
    suspend fun borrar(viaje:Viaje)=dao.eliminar(viaje)
    fun historial():Flow<Historial> = dao.historial().map<List<Viaje>,Historial>{ Historial.Listo(it) }
        .catch { emit(Historial.Fallido) }
    fun alertas(id:String)=dao.alertas(id)
    fun puntos(id:String)=dao.puntos(id)
    fun interrupciones(id:String)=dao.interrupciones(id)
    suspend fun evaluar(id:String,respuesta:String){
        require(respuesta in listOf("Sí","No","No sé"))
        check(dao.evaluar(id,respuesta)==1)
    }
    fun eliminar(viaje:Viaje) { escrituras.trySend { dao.eliminar(viaje) } }
}
