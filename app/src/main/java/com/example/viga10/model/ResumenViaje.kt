package com.example.viga10.model

import com.example.viga10.*

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DatosInforme(val puntos:List<PuntoUbicacion>,val alertas:List<Alerta>,val pausas:List<InterrupcionMonitoreo>)
data class EventoViaje(val id:String,val tiempo:Long?,val hora:String,val titulo:String,
    val dato:String="",val alerta:Alerta?=null,val numero:Int?=null){
    val localizado get()=alerta?.latitud!=null && alerta.longitud!=null
}

class ResumenViaje(val viaje:Viaje,val datos:DatosInforme){
    private val inicio=viaje.inicioReloj
    val origenGps=datos.puntos.firstOrNull()?.takeIf {
        inicio==null || it.tiempo-inicio in 0L..10000L
    }
    val destinoGps=datos.puntos.lastOrNull()?.takeIf {
        viaje.estado=="COMPLETED" && (inicio==null || it.tiempo-(inicio+viaje.transcurrido) in -10000L..4000L)
    }
    private fun coordenadas(p:PuntoUbicacion?)=if(p==null) "Sin señal" else
        "%.5f, %.5f".format(java.util.Locale.US,p.latitud,p.longitud)
    val extremos=when {
        datos.puntos.isEmpty()->emptyList()
        inicio==null ->listOf("Primer punto   "+coordenadas(datos.puntos.first()),"Último punto   "+coordenadas(datos.puntos.last()))
        else ->listOf("Origen GPS   "+coordenadas(origenGps),"Destino GPS   "+coordenadas(destinoGps))
    }
    val alarmas=datos.alertas.count{it.nivel=="Alarma"}
    val avisos=datos.alertas.count{it.nivel=="Aviso"}
    val reinicios=datos.alertas.count{it.nivel=="Reinicio"}
    val cobertura=(100*viaje.supervisado/viaje.transcurrido.coerceAtLeast(1)).coerceIn(0,100)
    val promedio=if(datos.puntos.size<2 || viaje.transcurrido<=0)"—" else "%.1f km/h".format(viaje.metros*3600/viaje.transcurrido)
    private val cierres=datos.alertas.filter{it.nivel=="Aviso" || it.nivel=="Alarma"}
    val titulo=when{
        alarmas>0->if(alarmas==1)"1 alarma detectada" else "$alarmas alarmas detectadas"
        avisos>0->if(avisos==1)"1 advertencia" else "$avisos advertencias"
        cobertura<90 || viaje.estado!="COMPLETED"->"Monitoreo incompleto"
        else->"Sin alertas detectadas"
    }
    val consejo=when{
        datos.alertas.count{it.evaluacion=="No"}>=2->"Marcaste varias falsas alarmas. Prueba a recalibrar los ojos."
        alarmas>0->"Si sientes sueño, detente en un lugar seguro y descansa."
        cobertura<90->"Revisa la iluminación y la posición del celular antes de salir."
        else->"Planifica pausas para descansar en tus próximos viajes."
    }
    val estadisticas=listOf("Parpadeos" to viaje.parpadeos.toString(),
        "Cierre más largo registrado" to (cierres.maxOfOrNull{it.duracion}?.let{"%.1f s".format(it/1000.0)}?:"—"),
        "Tiempo monitoreado" to reloj(viaje.supervisado),
        "Sin seguimiento" to reloj((viaje.transcurrido-viaje.supervisado).coerceAtLeast(0)),
        "Interrupciones" to datos.pausas.size.toString(),
        "Reinicios registrados" to reinicios.toString(),
        "Marcadas como falsas" to datos.alertas.count{it.evaluacion=="No"}.toString())
    private val formato=DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
    private fun hora(ms:Long)=if(viaje.simulacion)"+"+reloj(ms) else formato.format(Instant.ofEpochMilli(viaje.inicio+ms))
    val eventos:List<EventoViaje> = run{
        var numero=0
        val alertas=datos.alertas.sortedBy{it.tiempo}.map{a->
            val n=if(a.nivel=="Alarma") ++numero else null
            val nombre=when(a.nivel){
                "Alarma"->"Alarma $n"
                "Reinicio"->"Reinicio manual"
                "Aviso"->"Advertencia"
                else->a.nivel
            }
            EventoViaje(a.id,a.tiempo,hora(a.tiempo),nombre,if(a.duracion>0)"%.1f s".format(a.duracion/1000.0) else "",a,n)
        }
        val pausas=datos.pausas.map{i->EventoViaje(i.id,i.tiempoViaje,i.tiempoViaje?.let(::hora)?:"Sin hora",i.motivo,
            i.fin?.let{reloj((it-i.inicio).coerceAtLeast(0))}?:"")}
        (alertas+pausas).sortedBy{it.tiempo?:Long.MAX_VALUE}
    }
    val ubicados=eventos.filter{it.localizado}
}
