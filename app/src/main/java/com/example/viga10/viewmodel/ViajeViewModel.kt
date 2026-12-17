package com.example.viga10.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import kotlinx.coroutines.flow.*

// El estado de presentación sobrevive a la rotación sin retener la actividad ni la cámara.
class ViajeViewModel(app:Application):AndroidViewModel(app) {
    internal val repositorio=RepositorioViajes.abrir(app)
    private val preferenciasGuardadas=app.preferenciasGuardadas
    val opciones=preferenciasGuardadas.data
    fun prepararSesion(){
        // Una actividad recreada no puede continuar una captura que ya se cerró.
        if(pantalla=="Cámara" || pantalla=="Finalizando") pantalla="Inicio"
        repositorio.recuperar()
    }

    var preferencias by mutableStateOf<Preferences>(emptyPreferences())
    fun <T> guardarPreferencia(clave:Preferences.Key<T>,valor:T) {
        preferencias=preferencias.toMutablePreferences().apply{this[clave]=valor}
        escrituras.trySend { preferenciasGuardadas.edit { it[clave]=valor } }
    }
    var pantalla by mutableStateOf("Inicio")
    var origen by mutableStateOf("")
    var destino by mutableStateOf("")
    var puntoOrigen:Lugar?=null
    var puntoDestino:Lugar?=null
    var seleccionado by mutableStateOf(Viaje())
    fun restablecer(soloPerfil:Boolean){
        preferencias=preferencias.toMutablePreferences().apply{limpiarOpciones(soloPerfil)}
        escrituras.trySend{preferenciasGuardadas.edit{it.limpiarOpciones(soloPerfil)}}
    }


    fun historial()=repositorio.historial()
    fun registros()=repositorio.registros()
    fun alertas(id:String)=repositorio.alertas(id)
    suspend fun borrar(viaje:Viaje)=repositorio.borrar(viaje)
    suspend fun renombrar(id:String,nombre:String)=repositorio.renombrar(id,nombre)
    suspend fun evaluar(id:String,respuesta:String)=repositorio.evaluar(id,respuesta)
    fun eliminar(viaje:Viaje)=repositorio.eliminar(viaje)
    fun informe(id:String)=combine(repositorio.puntos(id),repositorio.alertas(id),
        repositorio.interrupciones(id)){p,a,i->DatosInforme(p,a,i)}
}
