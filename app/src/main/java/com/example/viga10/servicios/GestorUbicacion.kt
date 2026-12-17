package com.example.viga10.servicios

import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*
import kotlinx.coroutines.*

class GestorUbicacion(contexto:Context, recibir:(Location)->Unit){
    private val gps=LocationServices.getFusedLocationProviderClient(contexto)
    private val receptor=object:LocationCallback(){
        override fun onLocationResult(resultado:LocationResult){
            resultado.lastLocation?.let(recibir)
        }
    }
    @Suppress("MissingPermission")
    fun iniciar(){
        gps.requestLocationUpdates(LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,5000).setMaxUpdateAgeMillis(0).setWaitForAccurateLocation(false).build(),receptor,Looper.getMainLooper())
    }
    fun detener(){gps.removeLocationUpdates(receptor)}

    @Suppress("MissingPermission")
    suspend fun posicionFinal():Location? {
        val token=com.google.android.gms.tasks.CancellationTokenSource()
        val respuesta=CompletableDeferred<Location?>()
        return try {
            val pedido=CurrentLocationRequest.Builder().setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(1000).setDurationMillis(3500).build()
            gps.getCurrentLocation(pedido,token.token).addOnCompleteListener {
                respuesta.complete(if(it.isSuccessful) it.result else null)
            }
            withTimeoutOrNull(4000){respuesta.await()}
        } catch(e:SecurityException){null}
          catch(e:IllegalStateException){null}
          finally { token.cancel() }
    }
}
