package com.example.viga10.data

import com.example.viga10.model.*

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

// Orden FIFO para que el viaje exista antes de insertar sus puntos y alertas.
internal val escrituras=Channel<suspend ()->Unit>(Channel.UNLIMITED)
private val io=CoroutineScope(SupervisorJob()+Dispatchers.IO).also { scope ->
    scope.launch { for(task in escrituras) runCatching { task() }.onFailure { android.util.Log.e("Vigia","Error de almacenamiento",it) } }
}



sealed interface Historial {
    data object Cargando:Historial
    data object Fallido:Historial
    data class Listo(val viajes:List<Viaje>):Historial
}

class RepositorioViajes(private val dao: ViajesDao) {
    companion object {
        fun abrir(contexto:Context):RepositorioViajes {
            val base=Room.databaseBuilder(contexto.applicationContext,BaseDatosVigia::class.java,"vigia.db")
                .addMigrations(migracionInforme,migracionNombres,migracionReloj).build()
            return RepositorioViajes(base.viajes())
        }
    }

    fun recuperar(){ escrituras.trySend { dao.recuperar() } }
    fun guardar(viaje:Viaje){ escrituras.trySend { dao.guardar(viaje) } }
    fun guardar(alerta:Alerta){ escrituras.trySend { dao.guardar(alerta) } }
    fun guardar(punto:PuntoUbicacion,viaje:Viaje?=null){
        escrituras.trySend { dao.guardar(punto); viaje?.let { dao.guardar(it) } }
    }
    fun guardar(pausa:InterrupcionMonitoreo,viaje:Viaje?=null){
        escrituras.trySend { dao.guardar(pausa); viaje?.let { dao.guardar(it) } }
    }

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
