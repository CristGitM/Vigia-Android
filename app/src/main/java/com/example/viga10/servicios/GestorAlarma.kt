package com.example.viga10.servicios

import android.content.Context
import android.media.*
import android.os.*
import android.speech.tts.TextToSpeech
import androidx.datastore.preferences.core.Preferences
import com.example.viga10.R
import com.example.viga10.data.*
import java.util.Locale

/** Recursos de audio asociados al ciclo de vida de la actividad. */
class GestorAlarma(private val contexto:Context,private val opciones:()->Preferences) {
    private val preferencias get()=opciones()
    private var tono:ToneGenerator?=null
    private var volumenActual=-1
    private var altavoz:MediaPlayer?=null
    private var vozAlarma=false
    private var vozDisponible=false
    private val vibrador by lazy { contexto.getSystemService(Vibrator::class.java) }
    private var voz:TextToSpeech?=null
    fun iniciar(){
        voz=TextToSpeech(contexto){ if(it==TextToSpeech.SUCCESS) vozDisponible=(voz?.setLanguage(Locale.forLanguageTag("es-ES"))?:-1)>=0 }
    }
    fun decir(texto:String) { voz?.speak(texto,TextToSpeech.QUEUE_FLUSH,null,"guia") }
    fun detenerAudio(){
        tono?.stopTone()
        altavoz?.release()
        altavoz=null
        if(vozAlarma) voz?.stop()
        vozAlarma=false
    }

    fun detenerPrueba(){
        detenerAudio()
        vibrador?.cancel()
    }

    private fun reproducirTono(codigo:Int,duracion:Int){
        val volumen=preferencias.volumen()
        if(volumenActual!=volumen || tono==null){
            tono?.release()
            tono=runCatching{ToneGenerator(AudioManager.STREAM_ALARM,volumen)}.getOrNull()
            volumenActual=volumen
        }
        tono?.startTone(codigo,duracion)
    }

    private fun sonar(tipo:Int){
        if(tipo==3 && vozAlarma && voz?.isSpeaking==true) return
        detenerAudio()
        val volumen=preferencias.volumen()/100f
        if(tipo==3 && vozDisponible){
            val params=Bundle().apply{
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM,AudioManager.STREAM_ALARM)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,volumen)
            }
            vozAlarma=voz?.speak("Atención. Cierre ocular. Detente en un lugar seguro.",TextToSpeech.QUEUE_FLUSH,params,"alarma")==TextToSpeech.SUCCESS
            if(vozAlarma) return
        }
        if(tipo==1 || tipo==2){
            val recurso=if(tipo==1) R.raw.pitido else R.raw.sirena
            val atributos=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val iniciado=runCatching{
                val equipo=MediaPlayer.create(contexto,recurso,atributos,0)?:return@runCatching false
                altavoz=equipo
                equipo.setVolume(volumen,volumen)
                equipo.setOnCompletionListener{if(altavoz===it){altavoz=null;it.release()}}
                equipo.start()
                true
            }.getOrDefault(false)
            if(iniciado) return
            detenerAudio()
        }
        reproducirTono(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,900)
    }

    fun probar(tipo:Int?=null){
        detenerPrueba()
        val audio=contexto.getSystemService(AudioManager::class.java)
        val aviso=when{
            preferencias[claveSonido]==false -> "Sonido desactivado"
            audio?.getStreamVolume(AudioManager.STREAM_ALARM)==0 -> "El volumen de alarmas del teléfono está en cero"
            (tipo?:preferencias.sonido())==3 && !vozDisponible -> "Voz en español no disponible. Se usará la alarma clásica."
            else->null
        }
        if(aviso!=null) android.widget.Toast.makeText(contexto,aviso,android.widget.Toast.LENGTH_SHORT).show()
        if(tipo==null) emitirSonido(true)
        else if(preferencias[claveSonido]!=false) sonar(tipo)
    }

    fun emitirSonido(alarma:Boolean=false,perdido:Boolean=false) {
        if(preferencias[claveSonido]!=false){
            if(alarma) sonar(preferencias.sonido())
            else reproducirTono(if(perdido) ToneGenerator.TONE_PROP_NACK else ToneGenerator.TONE_PROP_ACK,280)
        }
        if(alarma && preferencias[claveVibracion]!=false) vibrador?.vibrate(VibrationEffect.createOneShot(650,100))
    }

    fun detenerTodo(){ voz?.stop(); detenerPrueba() }
    fun cerrar(){ detenerTodo(); voz?.shutdown(); tono?.release() }
}
