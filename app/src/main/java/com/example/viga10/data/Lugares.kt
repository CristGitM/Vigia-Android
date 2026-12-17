package com.example.viga10.data

import com.example.viga10.model.*

import android.content.Context
import android.location.Geocoder
import android.net.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import org.json.JSONArray
import org.osmdroid.util.GeoPoint
import java.util.Locale

data class Lugar(val nombre:String,val lat:Double?=null,val lon:Double?=null){
    fun punto()=if(lat!=null && lon!=null) GeoPoint(lat,lon) else null
}

internal fun mismoTramo(inicio:Long,fin:Long)=fin-inicio in 0L until 20000L

internal fun tramosGps(puntos:List<PuntoUbicacion>):List<IntRange> = buildList {
    var inicio=0
    for(i in 1 until puntos.size) if(!mismoTramo(puntos[i-1].tiempo,puntos[i].tiempo)){
        add(inicio until i)
        inicio=i
    }
    if(puntos.isNotEmpty()) add(inicio..puntos.lastIndex)
}

internal fun recientesNuevos(anteriores:List<Lugar>,inicio:Lugar?,fin:Lugar?)=
    (listOfNotNull(fin,inicio)+anteriores).distinctBy{it.nombre.lowercase()}.take(6)

internal fun Context.recientes():List<Lugar> = runCatching {
    val lista=JSONArray(getSharedPreferences("lugares",0).getString("recientes","[]"))
    List(lista.length()){i->
        val fila=lista.getJSONArray(i)
        Lugar(fila.getString(0),if(fila.isNull(1)) null else fila.getDouble(1),
            if(fila.isNull(2)) null else fila.getDouble(2))
    }
}.getOrDefault(emptyList())

internal fun Context.guardarLugares(lista:List<Lugar>){
    val datos=JSONArray()
    lista.forEach{datos.put(JSONArray().put(it.nombre).put(it.lat).put(it.lon))}
    getSharedPreferences("lugares",0).edit().putString("recientes",datos.toString()).apply()
}

@Composable internal fun hayInternet():Boolean{
    val red=LocalContext.current.getSystemService(ConnectivityManager::class.java)
    fun disponible()=red.getNetworkCapabilities(red.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true
    var activo by remember{mutableStateOf(disponible())}
    DisposableEffect(red){
        val cambios=object:ConnectivityManager.NetworkCallback(){
            override fun onCapabilitiesChanged(network:Network,cap:NetworkCapabilities){
                activo=cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
            override fun onLost(network:Network){activo=false}
        }
        red.registerDefaultNetworkCallback(cambios)
        onDispose{red.unregisterNetworkCallback(cambios)}
    }
    return activo
}

@Suppress("DEPRECATION")
internal suspend fun Context.buscarDireccion(texto:String):List<Lugar> = withContext(Dispatchers.IO){
    try {
        Geocoder(applicationContext,Locale("es","PE")).getFromLocationName(texto,6).orEmpty()
            .filter{it.hasLatitude() && it.hasLongitude()}
            .map{Lugar(it.getAddressLine(0)?:texto,it.latitude,it.longitude)}.distinct()
    } catch(e:java.io.IOException){emptyList()}
      catch(e:RuntimeException){if(e is CancellationException) throw e else emptyList()}
}
