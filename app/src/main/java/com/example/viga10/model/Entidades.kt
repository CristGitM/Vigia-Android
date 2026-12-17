package com.example.viga10.model


import androidx.room.*
import java.util.UUID

fun generarId() = UUID.randomUUID().toString()

@Entity(tableName="Trip")
data class Viaje(@PrimaryKey val id:String = generarId(), @ColumnInfo(name="start") val inicio:Long = System.currentTimeMillis(),
    @ColumnInfo(name="elapsed") val transcurrido:Long=0, @ColumnInfo(name="monitored") val supervisado:Long=0, @ColumnInfo(name="closed") val cerrado:Long=0, @ColumnInfo(name="blinks") val parpadeos:Int=0,
    @ColumnInfo(name="meters") val metros:Double=0.0, @ColumnInfo(name="destination") val destino:String="", @ColumnInfo(name="demo") val simulacion:Boolean=false,
    @ColumnInfo(name="status") val estado:String="ACTIVE", @ColumnInfo(name="origin") val origen:String="", val nombre:String?=null, val inicioReloj:Long?=null)

@Entity(tableName="LocationPoint", indices=[Index("tripId")], foreignKeys=[ForeignKey(entity=Viaje::class,parentColumns=["id"],childColumns=["tripId"],onDelete=ForeignKey.CASCADE)])
data class PuntoUbicacion(@PrimaryKey val id:String=generarId(), @ColumnInfo(name="tripId") val idViaje:String, @ColumnInfo(name="time") val tiempo:Long,
    @ColumnInfo(name="lat") val latitud:Double,@ColumnInfo(name="lon") val longitud:Double,@ColumnInfo(name="speed") val velocidad:Float?=null)

@Entity(tableName="Alert", indices=[Index("tripId")], foreignKeys=[ForeignKey(entity=Viaje::class,parentColumns=["id"],childColumns=["tripId"],onDelete=ForeignKey.CASCADE)])
data class Alerta(@PrimaryKey val id:String=generarId(),@ColumnInfo(name="tripId") val idViaje:String,@ColumnInfo(name="time") val tiempo:Long,
    @ColumnInfo(name="duration") val duracion:Long,@ColumnInfo(name="level") val nivel:String,@ColumnInfo(name="lat") val latitud:Double?,@ColumnInfo(name="lon") val longitud:Double?,@ColumnInfo(name="speed") val velocidad:Float?, val evaluacion:String?=null)

@Entity(tableName="MonitoringInterruption", indices=[Index("tripId")], foreignKeys=[ForeignKey(entity=Viaje::class,parentColumns=["id"],childColumns=["tripId"],onDelete=ForeignKey.CASCADE)])
data class InterrupcionMonitoreo(@PrimaryKey val id:String=generarId(),@ColumnInfo(name="tripId") val idViaje:String,
    @ColumnInfo(name="start") val inicio:Long,@ColumnInfo(name="reason") val motivo:String,@ColumnInfo(name="end") val fin:Long?=null,val tiempoViaje:Long?=null)

data class RegistroViaje(@Embedded val viaje:Viaje,val alarmas:Int,val conGps:Boolean)

