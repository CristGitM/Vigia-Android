package com.example.viga10.data

import com.example.viga10.model.*

import android.content.Context
import androidx.room.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow

val Context.preferenciasGuardadas by preferencesDataStore("vigia")
val claveGps = booleanPreferencesKey("gps")
val claveSonido = booleanPreferencesKey("audio")
val claveVibracion = booleanPreferencesKey("vibration")
val ofertaMostrada = booleanPreferencesKey("asked")
val sensibilidad = intPreferencesKey("sensitivity")
val perfil = stringPreferencesKey("profile")
val descanso = booleanPreferencesKey("rest")
val claveTema = intPreferencesKey("theme")

@Dao
interface ViajesDao {
    @Query("""SELECT t.*,
        (SELECT COUNT(*) FROM Alert a WHERE a.tripId=t.id AND a.level='Alarma') AS alarmas,
        EXISTS(SELECT 1 FROM LocationPoint p WHERE p.tripId=t.id) AS conGps
        FROM Trip t ORDER BY t.start DESC""")
    fun registros():Flow<List<RegistroViaje>>
    @Query("UPDATE Trip SET nombre=:nombre WHERE id=:id")
    suspend fun renombrar(id:String,nombre:String?):Int
    @Query("UPDATE Alert SET evaluacion=:respuesta WHERE id=:id AND level='Alarma'")
    suspend fun evaluar(id:String,respuesta:String):Int
    @Upsert suspend fun guardar(t:Viaje)
    @Upsert suspend fun guardar(a:Alerta)
    @Upsert suspend fun guardar(p:PuntoUbicacion)
    @Upsert suspend fun guardar(i:InterrupcionMonitoreo)
    @Delete suspend fun eliminar(t:Viaje)
    @Query("SELECT * FROM Trip ORDER BY start DESC") fun historial():Flow<List<Viaje>>
    @Query("SELECT * FROM Alert WHERE tripId=:id ORDER BY time") fun alertas(id:String):Flow<List<Alerta>>
    @Query("SELECT * FROM LocationPoint WHERE tripId=:id ORDER BY time") fun puntos(id:String):Flow<List<PuntoUbicacion>>
    @Query("SELECT * FROM MonitoringInterruption WHERE tripId=:id ORDER BY start") fun interrupciones(id:String):Flow<List<InterrupcionMonitoreo>>
    @Query("UPDATE Trip SET status='INCOMPLETE' WHERE status IN ('ACTIVE','INTERRUPTED')") suspend fun recuperar()
}

@Database(entities=[Viaje::class, Alerta::class,PuntoUbicacion::class,InterrupcionMonitoreo::class],version=4,exportSchema=false)
abstract class BaseDatosVigia:RoomDatabase() { abstract fun viajes():ViajesDao }


val migracionInforme=object:androidx.room.migration.Migration(1,2){
    override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
        db.execSQL("ALTER TABLE Alert ADD COLUMN evaluacion TEXT")
        db.execSQL("ALTER TABLE MonitoringInterruption ADD COLUMN tiempoViaje INTEGER")
    }
}

val migracionNombres=object:androidx.room.migration.Migration(2,3){
    override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
        db.execSQL("ALTER TABLE Trip ADD COLUMN nombre TEXT")
    }
}

val migracionReloj=object:androidx.room.migration.Migration(3,4){
    override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
        db.execSQL("ALTER TABLE Trip ADD COLUMN inicioReloj INTEGER")
    }
}

val mantenerCamara=booleanPreferencesKey("mantenerCamara")
val fechaPerfil=longPreferencesKey("fechaPerfil")
val minutosDescanso=intPreferencesKey("minutosDescanso")
val tipoSonido=intPreferencesKey("tipoSonido")
val volumenAlarma=intPreferencesKey("volumenAlarma")
val modoSimulado=booleanPreferencesKey("modoSimulado")
val intervalos=listOf(30,60,120,180,240)
val sonidos=listOf("Alarma clásica","Pitido intermitente","Sirena","Alerta por voz")
val temas=listOf("Según el sistema","Claro","Oscuro")

fun Preferences.intervaloMs()=(this[minutosDescanso]?.takeIf{it in intervalos}?:120)*60000L
fun Preferences.volumen()=(this[volumenAlarma]?:80).coerceIn(10,100)
fun Preferences.sonido()=(this[tipoSonido]?:0).coerceIn(sonidos.indices)
fun MutablePreferences.limpiarOpciones(soloPerfil:Boolean){
    if(soloPerfil){
        if(contains(perfil)) remove(perfil)
        if(contains(fechaPerfil)) remove(fechaPerfil)
        if(contains(ofertaMostrada)) remove(ofertaMostrada)
    }else{
        if(contains(mantenerCamara)) remove(mantenerCamara)
        if(contains(minutosDescanso)) remove(minutosDescanso)
        if(contains(tipoSonido)) remove(tipoSonido)
        if(contains(volumenAlarma)) remove(volumenAlarma)
        if(contains(modoSimulado)) remove(modoSimulado)
        if(contains(claveTema)) remove(claveTema)
        if(contains(sensibilidad)) remove(sensibilidad)
        if(contains(claveSonido)) remove(claveSonido)
        if(contains(claveVibracion)) remove(claveVibracion)
        if(contains(claveGps)) remove(claveGps)
        if(contains(descanso)) remove(descanso)
    }
}
