package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import android.Manifest
import androidx.activity.viewModels
import com.example.viga10.viewmodel.ViajeViewModel
import android.content.pm.PackageManager
import android.location.Location
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*

fun ahora()=SystemClock.elapsedRealtime()
fun reloj(ms:Long)="%02d:%02d:%02d".format(ms/3600000,ms/60000%60,ms/1000%60)
open class Sesion:ComponentActivity() {
    val modelo by viewModels<ViajeViewModel>()
    private val repositorio get()=modelo.repositorio
    var preferencias:Preferences
        get()=modelo.preferencias
        set(valor){ modelo.preferencias=valor }
    fun <T> guardarPreferencia(clave:Preferences.Key<T>,valor:T)=modelo.guardarPreferencia(clave,valor)
    var pantalla:String
        get()=modelo.pantalla
        set(valor){ modelo.pantalla=valor }
    var etapa by mutableStateOf("")
    val simulacion get()=preferencias[modoSimulado]==true
    var puntosVisibles by mutableStateOf(true)
    var conteoPrueba by mutableStateOf(ConteoPrueba())
        private set
    fun reiniciarPrueba(nuevos:Ajustes=ajustes){
        if(!diagnostico || viaje!=null) return
        detenerPrueba()
        lectura=analizador.reiniciar()
        conteoPrueba=ConteoPrueba()
        ultimoSonido=0L
        ajustes=nuevos
    }
    var diagnostico by mutableStateOf(false)
    var puntoOrigen:Lugar?
        get()=modelo.puntoOrigen
        set(valor){ modelo.puntoOrigen=valor }
    var puntoDestino:Lugar?
        get()=modelo.puntoDestino
        set(valor){ modelo.puntoDestino=valor }
    var destino:String
        get()=modelo.destino
        set(valor){ modelo.destino=valor }
    var origen:String
        get()=modelo.origen
        set(valor){ modelo.origen=valor }
    var viaje by mutableStateOf<Viaje?>(null)
    var seleccionado:Viaje
        get()=modelo.seleccionado
        set(valor){ modelo.seleccionado=valor }
    var fotograma by mutableStateOf<Fotograma?>(null)
    var lectura by mutableStateOf(Lectura())
    var error by mutableStateOf("")
    var enPrimerPlano by mutableStateOf(false)
    var instante by mutableLongStateOf(0L)
    var desde by mutableLongStateOf(0L)
    var manual=false
    var ajustes by mutableStateOf(Ajustes())
    var punto by mutableStateOf<PuntoUbicacion?>(null)
    private var interrupcion:InterrupcionMonitoreo?=null
    private var evento:Alerta?=null
    private var analizador=AnalizadorSomnolencia()
    var calibrando=false
        private set
    private var estable=0L
    private var iniciado=0L
    private var ultimoFotograma=0L
    private var ultimoSonido=0L
    private var ultimoGuardado=0L
    var proximoDescanso by mutableLongStateOf(7200000L)
        private set
    var avisoDescansoHasta by mutableLongStateOf(0L)
        private set
    var reinicioHasta by mutableLongStateOf(0L)
        private set
    var totalAlarmas by mutableIntStateOf(0)
        private set

    fun reiniciarEscaneo(){
        if(viaje==null || !lectura.alarma) return
        detenerPrueba()
        lectura=analizador.reiniciar()
        ultimoSonido=0L
        evento=null
        val t=viaje?:return
        val p=punto?.takeIf { ahora()-it.tiempo<15000 }
        val reinicio=Alerta(idViaje=t.id,tiempo=t.transcurrido,duracion=0,nivel="Reinicio",latitud=p?.latitud,longitud=p?.longitud,velocidad=p?.velocidad)
        repositorio.guardar(reinicio)
        reinicioHasta=ahora()+900L
        if(error.isNotEmpty()) error=""
    }

    private val abiertos=mutableListOf<Pair<Ojos,Ojos>>()
    private val cerrados=mutableListOf<Pair<Ojos,Ojos>>()
    private val alarmas by lazy { GestorAlarma(this){preferencias} }
    fun detenerPrueba()=alarmas.detenerPrueba()
    fun detenerAudio()=alarmas.detenerAudio()
    fun probar(tipo:Int?=null)=alarmas.probar(tipo)
    private fun decir(texto:String)=alarmas.decir(texto)
    private fun emitirSonido(alarma:Boolean=false,perdido:Boolean=false)=alarmas.emitirSonido(alarma,perdido)

    fun permitido(p:String)=checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED
    private val permisos=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if(permitido(Manifest.permission.CAMERA)) preparar() else pantalla="Permiso"
    }
    fun solicitar(modo:String="viaje") {
        manual=modo=="cal"
        diagnostico=modo=="diagnostico"
        val lista=mutableListOf(Manifest.permission.CAMERA)
        if(!manual && !diagnostico && !simulacion && preferencias[claveGps]!=false && !permitido(Manifest.permission.ACCESS_COARSE_LOCATION))
            lista.addAll(listOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION))
        if(lista.all(::permitido)) preparar() else permisos.launch(lista.toTypedArray())
    }
    private fun preparar() {
        pantalla="Cámara"
        error=""
        estable=0
        fotograma=null
        lectura=Lectura()
        analizador=AnalizadorSomnolencia()
        if(diagnostico){
            puntosVisibles=true
            conteoPrueba=ConteoPrueba()
            ultimoSonido=0
        }
        ajustes=configuracion()
        calibrando=false
        cambiar(when {
            diagnostico -> "Diagnóstico"
            manual || preferencias[ofertaMostrada]!=true -> "Oferta"
            else -> "Preparación"
        })
    }

    fun prepararRostro(conCalibracion:Boolean) {
        error=""
        estable=0L
        calibrando=conCalibracion
        if(!manual) guardarPreferencia(ofertaMostrada,true)
        cambiar("Preparación")
        if(conCalibracion) decir("Centra tu rostro")
    }

    fun omitirCalibracion() {
        if(manual) salir() else prepararRostro(false)

    }
    fun configuracion():Ajustes {
        val p=preferencias[perfil]?.split(",")?.map{it.toFloat()}?:listOf(.7f,.7f,.2f,.2f)
        val ajuste=(1-(preferencias[sensibilidad]?:1))*.07f
        return Ajustes(false,(p[0]+ajuste).coerceIn(.1f,.98f),(p[1]+ajuste).coerceIn(.1f,.98f))
    }
    fun cambiar(nombre:String) {
        etapa=nombre
        desde=ahora()
        if(nombre=="Abiertos") { abiertos.clear(); cerrados.clear(); decir("Mira al frente con los ojos abiertos") }
        if(nombre=="Cerrados") decir("Cierra los ojos")
    }
    fun restablecer(soloPerfil:Boolean){
        detenerAudio()
        modelo.restablecer(soloPerfil)
    }

    fun iniciar() {
        guardarPreferencia(ofertaMostrada,true)
        if(manual) { salir(); return }
        if(fotograma?.parpadeo==null || ahora()-ultimoFotograma>600) { prepararRostro(false); return }
        iniciado=ahora()
        totalAlarmas=0
        avisoDescansoHasta=0
        reinicioHasta=0
        ultimoSonido=0
        avisoEmitido=false
        proximoDescanso=preferencias.intervaloMs()
        ajustes=configuracion()
        val t=Viaje(inicioReloj=if(simulacion) null else iniciado,destino=if(simulacion) "" else destino,origen=if(simulacion) "" else origen,simulacion=simulacion)
        viaje=t
        repositorio.guardar(t)
        cambiar("Viaje")
        emitirSonido()
        localizar()
    }
    private fun escalado(ms:Long)=if(simulacion) ms*120 else ms
    fun alRecibirFotograma(f:Fotograma) {
        if(diagnostico && f.configuracion!=ajustes) return
        val n=ahora()
        if(n-ultimoFotograma>500) estable=0
        ultimoFotograma=n
        fotograma=f
        val b=f.parpadeo
        val e=f.indiceOcular
        if(etapa=="Preparación") {
            if(b==null || e==null || !f.centrado) estable=0 else {
                if(estable==0L) estable=n
                if(n-estable>=1200){
                    if(calibrando) cambiar("Abiertos") else iniciar()
                }
            }
            return
        }
        if(etapa=="Abiertos" || etapa=="Cerrados") {
            val faseInicial=etapa=="Abiertos"
            if(n-desde>PAUSA_GUIA && f.centrado && b!=null && e!=null) (if(faseInicial) abiertos else cerrados).add(b to e)
            if(n-desde>=PAUSA_GUIA+duracionMuestra(etapa)) {
                if(faseInicial) cambiar("Cerrados") else {
                    decir("Abre los ojos")
                    val valores=calibrar(abiertos,cerrados)
                    if(valores==null) cambiar("Repetir") else {
                        guardarPreferencia(perfil,valores.joinToString(","))
                        guardarPreferencia(fechaPerfil,System.currentTimeMillis())
                        guardarPreferencia(ofertaMostrada,true)
                        cambiar("Listo")
                    }
                }
            }
            return
        }
        if(etapa!="Viaje" && !diagnostico) return
        val ojos=if(ajustes.usarGeometria) e else b
        val r=analizador.actualizar(n,ojos,ajustes)
        if(lectura.alarma && !r.alarma) { detenerPrueba() }
        if(diagnostico) conteoPrueba=conteoPrueba.registrar(lectura,r)
        lectura=r
        if(diagnostico) { if(r.alarma && n-ultimoSonido>1100) { emitirSonido(true); ultimoSonido=n }; return }
        if(ojos==null) { interrumpir("Rostro ausente"); return }
        reanudarViaje()
        val t=viaje?:return
        viaje=t.copy(supervisado=t.supervisado+escalado(r.msValidos),cerrado=t.cerrado+escalado(r.msCerrados),parpadeos=t.parpadeos+if(r.parpadeo) 1 else 0)
        if(!r.cerrado) evento=null
        if(r.duracion>=1000) {
            val p=punto?.takeIf { n-it.tiempo<15000 }
            val nivel=if(r.duracion>=ajustes.espera) "Alarma" else "Aviso"
            val anteriorDato=evento
            val a=if(anteriorDato!=null && anteriorDato.nivel==nivel) anteriorDato.copy(duracion=r.duracion)
                else Alerta(id=anteriorDato?.id?:generarId(),idViaje=t.id,tiempo=t.transcurrido,duracion=r.duracion,nivel=nivel,latitud=p?.latitud,longitud=p?.longitud,velocidad=p?.velocidad)
            if(nivel=="Alarma" && anteriorDato?.nivel!="Alarma") totalAlarmas++
            evento=a
            repositorio.guardar(a)
            if(anteriorDato==null && nivel=="Aviso") emitirSonido()
        }
        if(r.alarma && n-ultimoSonido>=1050) { emitirSonido(true); ultimoSonido=n }
    }
    private fun interrumpir(motivo:String) {
        val t=viaje?:return
        if(interrupcion!=null) return
        evento=null
        analizador.actualizar(ahora(),null,ajustes)
        val i=InterrupcionMonitoreo(idViaje=t.id,inicio=ahora(),motivo=motivo,tiempoViaje=t.transcurrido)
        interrupcion=i
        val modificado=t.copy(estado="INTERRUPTED")
        viaje=modificado
        repositorio.guardar(i,modificado)
    }
    private fun reanudarViaje() {
        val i=interrupcion?:return
        interrupcion=null
        val terminado=i.copy(fin=ahora())
        viaje=viaje?.copy(estado="ACTIVE")
        repositorio.guardar(terminado)
    }
    private var avisoEmitido=false
    fun actualizarReloj() {
        instante=ahora()
        if(etapa in listOf("Abiertos","Cerrados") && (instante-ultimoFotograma>1300 || error.isNotEmpty())){
            decir("Abre los ojos")
            cambiar("Repetir")
        }
        val t=viaje?:return
        val transcurrido=escalado(instante-iniciado)
        if(instante-ultimoFotograma>1300) { interrumpir("Sin imagen"); fotograma=null }
        val g=interrupcion
        if(g==null) avisoEmitido=false else if(!avisoEmitido && instante-g.inicio>2500 && enPrimerPlano) {
            emitirSonido(perdido=true); avisoEmitido=true
        }
        if(simulacion && enPrimerPlano && instante-(punto?.tiempo?:0)>1000) {
            val u=1.0-kotlin.math.abs((transcurrido/1000.0)%1200/600-1.0)
            agregarPunto(-17.64+u*.015,-71.345+u*.022,18f)
        }
        if(transcurrido>=proximoDescanso && preferencias[descanso]!=false) {
            proximoDescanso+=preferencias.intervaloMs()
            val a=Alerta(idViaje=t.id,tiempo=transcurrido,duracion=0,nivel="Descanso",latitud=punto?.latitud,longitud=punto?.longitud,velocidad=punto?.velocidad)
            repositorio.guardar(a)
            avisoDescansoHasta=instante+7000
            if(!lectura.alarma && enPrimerPlano) decir("Considera hacer una pausa en un lugar seguro")
        }
        val actual=viaje!!.copy(transcurrido=transcurrido)
        viaje=actual
        if(instante-ultimoGuardado>2000) { ultimoGuardado=instante; repositorio.guardar(actual) }
    }
    private val ubicacion by lazy {
        GestorUbicacion(this){l->
            val momento=l.elapsedRealtimeNanos/1000000
            if(enPrimerPlano && !simulacion && l.hasAccuracy() && l.accuracy<=80 &&
                momento>=iniciado && ahora()-momento in 0L..15000L && momento>(punto?.tiempo?:0L))
                agregarPunto(l.latitude,l.longitude,if(l.hasSpeed()) l.speed*3.6f else null,momento)
        }
    }
    private fun localizar() {
        if(viaje!=null && !simulacion && preferencias[claveGps]!=false && permitido(Manifest.permission.ACCESS_COARSE_LOCATION))
            ubicacion.iniciar()
    }
    private fun agregarPunto(latitud:Double,longitud:Double,velocidad:Float?,momento:Long=ahora()) {
        val t=viaje?:return
        val anteriorDato=punto
        val p=PuntoUbicacion(idViaje=t.id,tiempo=momento,latitud=latitud,longitud=longitud,velocidad=velocidad)
        viaje=conDistancia(t,anteriorDato,p)
        punto=p
        repositorio.guardar(p)
    }
    private fun conDistancia(t:Viaje,anteriorDato:PuntoUbicacion?,p:PuntoUbicacion):Viaje{
        if(anteriorDato!=null && mismoTramo(anteriorDato.tiempo,p.tiempo)) {
            val resultadoDistancia=FloatArray(1)
            Location.distanceBetween(p.latitud,p.longitud,anteriorDato.latitud,anteriorDato.longitud,resultadoDistancia)
            if(resultadoDistancia[0]>5 && (simulacion || resultadoDistancia[0]<.07*(p.tiempo-anteriorDato.tiempo))) return t.copy(metros=t.metros+resultadoDistancia[0])
        }
        return t
    }
    private fun terminarGps(final:Viaje,ultimo:PuntoUbicacion?,fin:Long){
        pantalla="Finalizando"
        lifecycleScope.launch{
            val l=ubicacion.posicionFinal()
            val momento=l?.elapsedRealtimeNanos?.div(1000000)?:0L
            if(l!=null && l.hasAccuracy() && l.accuracy<=80 && momento in (fin-1000)..(fin+4000)
                && momento>=iniciado && momento>(ultimo?.tiempo?:0L)){
                val p=PuntoUbicacion(idViaje=final.id,tiempo=momento,latitud=l.latitude,longitud=l.longitude,
                    velocidad=if(l.hasSpeed()) l.speed*3.6f else null)
                val actualizado=conDistancia(final,ultimo,p)
                seleccionado=actualizado
                repositorio.guardar(p,actualizado)
            }
            pantalla="Informe"
        }
    }
    fun salir() {
        alarmas.detenerTodo()
        ubicacion.detener()
        reanudarViaje()
        val t=viaje
        pantalla=if(manual || diagnostico) "Ajustes" else "Inicio"
        if(t!=null) {
            val fin=ahora()
            val final=t.copy(estado="COMPLETED",transcurrido=escalado(fin-iniciado))
            seleccionado=final
            repositorio.guardar(final)
            if(!t.simulacion && preferencias[claveGps]!=false && permitido(Manifest.permission.ACCESS_COARSE_LOCATION))
                terminarGps(final,punto,fin)
            else pantalla="Informe"
            puntoOrigen=null
            puntoDestino=null
            destino=""
            origen=""
        }
        viaje=null
        punto=null
        fotograma=null
        evento=null
        etapa=""
    }
    override fun onCreate(estadoGuardado:Bundle?) {
        super.onCreate(estadoGuardado)
        modelo.prepararSesion()
        alarmas.iniciar()
        lifecycleScope.launch { while(true){ if(pantalla=="Cámara") actualizarReloj(); delay(200) } }
    }
    override fun onResume(){ super.onResume(); enPrimerPlano=true; localizar() }
    override fun onPause(){
        enPrimerPlano=false
        if(pantalla=="Ajustes") detenerPrueba()
        if(diagnostico && pantalla=="Cámara"){
            detenerPrueba()
            lectura=analizador.reiniciar()
        }
        if(viaje!=null) { interrumpir("Aplicación en pausa"); emitirSonido(perdido=true) }
        estable=0
        if(etapa in listOf("Abiertos","Cerrados")) {
            decir("Abre los ojos")
            cambiar("Repetir")
        }
        ubicacion.detener()
        fotograma=null
        super.onPause()
    }
    override fun onDestroy(){ alarmas.cerrar(); super.onDestroy() }
}

