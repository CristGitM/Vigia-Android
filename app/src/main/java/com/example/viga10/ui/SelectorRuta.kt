package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.location.*
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.*
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.CustomZoomButtonsController
import java.util.Locale

@Composable
private fun CampoLugar(titulo:String,valor:String,activo:Boolean,alPulsar:()->Unit){
    val colores=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(if(activo) colores.primaryContainer else colores.surface,
        RoundedCornerShape(14.dp)).clickable(onClick=alPulsar).padding(12.dp,6.dp)){
        Text(titulo,style=MaterialTheme.typography.labelMedium,color=colores.primary)
        Text(valor,maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun ActividadPrincipal.SelectorRuta(area:Modifier){
    var inicio by remember{mutableStateOf(puntoOrigen)}
    var fin by remember{mutableStateOf(puntoDestino)}
    var editandoInicio by remember{mutableStateOf(false)}
    var buscar by remember{mutableStateOf(false)}
    var aviso by remember{mutableStateOf("")}
    var recientes by remember{mutableStateOf(recientes())}
    val conectado=hayInternet()
    val gpsActivo=preferencias[claveGps]!=false
    val mapa=remember{MapView(this).apply{
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        controller.setZoom(15.0)
        controller.setCenter(fin?.punto()?:inicio?.punto()?:GeoPoint(-17.64,-71.34))
    }}
    var solicitud by remember{mutableStateOf<CancellationTokenSource?>(null)}
    fun cancelar(){
        solicitud?.cancel()
        solicitud=null
        aviso=""
    }
    DisposableEffect(mapa){
        mapa.onResume()
        val toque=android.view.View.OnTouchListener{_,evento->
            if(evento.action==android.view.MotionEvent.ACTION_DOWN) cancelar()
            false
        }
        mapa.setOnTouchListener(toque)
        onDispose{solicitud?.cancel();mapa.onPause();mapa.onDetach()}
    }
    LaunchedEffect(conectado){mapa.setUseDataConnection(conectado);mapa.invalidate()}
    LaunchedEffect(inicio,fin){
        mapa.overlays.clear()
        inicio?.punto()?.let{mapa.marcar(it,"O",Color(0xff007856))}
        fin?.punto()?.let{mapa.marcar(it,"D",azulMarino)}
        mapa.invalidate()
    }
    fun elegir(lugar:Lugar?){
        cancelar()
        if(editandoInicio) inicio=lugar else fin=lugar
        lugar?.punto()?.let{mapa.controller.setCenter(it)}
        buscar=false
        if(editandoInicio) editandoInicio=false
    }
    @Suppress("MissingPermission")
    fun localizar(){
        cancelar()
        if(!permitido(Manifest.permission.ACCESS_COARSE_LOCATION)){
            aviso="Sin permiso de ubicación. Puedes elegir el punto manualmente."
            return
        }
        val token=CancellationTokenSource()
        solicitud=token
        aviso="Buscando tu ubicación…"
        val peticion=CurrentLocationRequest.Builder().setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setDurationMillis(12000).setMaxUpdateAgeMillis(15000).build()
        LocationServices.getFusedLocationProviderClient(this).getCurrentLocation(peticion,token.token)
            .addOnCompleteListener { tarea->
                if(token.token.isCancellationRequested) return@addOnCompleteListener
                solicitud=null
                val lugar=if(tarea.isSuccessful) tarea.result else null
                if(lugar==null) aviso="GPS sin señal. Elige un punto o inténtalo de nuevo."
                else {
                    val pos=GeoPoint(lugar.latitude,lugar.longitude)
                    mapa.controller.setCenter(pos)
                    aviso=if(lugar.accuracy>80) "Ubicación aproximada" else ""
                    if(editandoInicio) {
                        inicio=Lugar("GPS · %.5f, %.5f".format(Locale.US,pos.latitude,pos.longitude),pos.latitude,pos.longitude)
                        editandoInicio=false
                    }
                }
            }
    }
    val permisos=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){localizar()}
    fun usarGps(){
        if(permitido(Manifest.permission.ACCESS_COARSE_LOCATION)) localizar()
        else permisos.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION))
    }
    LaunchedEffect(Unit){
        if(gpsActivo && inicio==null && fin==null && permitido(Manifest.permission.ACCESS_COARSE_LOCATION)) localizar()
    }
    fun guardar(){
        puntoOrigen=inicio
        puntoDestino=fin
        origen=inicio?.nombre.orEmpty()
        destino=fin?.nombre.orEmpty()
        guardarLugares(recientesNuevos(recientes,inicio,fin))
        pantalla="Inicio"
    }
    BoxWithConstraints(area){
        val compacto=maxHeight<480.dp
        Column(Modifier.fillMaxSize()){
            Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
                TextButton({pantalla="Inicio"}){Text("‹ Volver")}
                Text("Recorrido",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f))
                TextButton({inicio=null;fin=null;guardar()}){Text("Sin destino")}
            }
            Row(Modifier.zIndex(1f).background(MaterialTheme.colorScheme.surface).padding(horizontal=12.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
                @Composable fun campo(esInicio:Boolean){
                    val valor=if(esInicio) inicio?.nombre?:if(gpsActivo) "GPS al iniciar" else "Elegir origen"
                        else fin?.nombre?:"Buscar destino"
                    CampoLugar(if(esInicio)"Origen" else "Destino",valor,editandoInicio==esInicio){
                        cancelar()
                        editandoInicio=esInicio
                        (if(esInicio) inicio else fin)?.punto()?.let{mapa.controller.setCenter(it)}
                        buscar=true
                    }
                }
                if(compacto){
                    Box(Modifier.weight(1f)){campo(true)}
                    Box(Modifier.weight(1f)){campo(false)}
                } else Column(Modifier.weight(1f)){campo(true);campo(false)}
                TextButton({cancelar();val previo=inicio;inicio=fin;fin=previo},enabled=inicio!=null && fin!=null){Text("⇅",style=MaterialTheme.typography.headlineSmall)}
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(top=10.dp).clipToBounds()){
                AndroidView(factory={mapa},modifier=Modifier.fillMaxSize().clipToBounds())
                Surface(Modifier.align(Alignment.TopCenter).padding(6.dp),shape=RoundedCornerShape(16.dp),shadowElevation=2.dp){
                    Text(aviso.ifBlank{if(!conectado) "Sin internet · Mapa parcial" else "Mueve el mapa para elegir el punto"},
                        Modifier.padding(10.dp,5.dp),style=MaterialTheme.typography.labelMedium)
                }
                Box(Modifier.align(Alignment.Center).offset(y=(-20).dp).size(40.dp)){
                    Canvas(Modifier.fillMaxSize()){
                        val radio=size.width*.39f
                        val centro=androidx.compose.ui.geometry.Offset(size.width/2,radio)
                        val tinta=if(editandoInicio) Color(0xff007856) else azulMarino
                        drawPath(androidx.compose.ui.graphics.Path().apply{
                            moveTo(size.width*.18f,size.height*.6f)
                            lineTo(size.width*.5f,size.height)
                            lineTo(size.width*.82f,size.height*.6f)
                            close()
                        },tinta)
                        drawCircle(tinta,radio,centro)
                        drawCircle(Color.White,radio*.43f,centro)
                    }
                }
                if(gpsActivo) FilledTonalButton({usarGps()},Modifier.align(Alignment.BottomEnd).padding(8.dp)){
                    Text(if(editandoInicio)"Usar mi ubicación" else "Centrar GPS")
                }
                Text("© OpenStreetMap",Modifier.align(Alignment.BottomStart).background(MaterialTheme.colorScheme.surface).padding(3.dp),style=MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.fillMaxWidth().padding(10.dp,5.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedButton({
                    val c=mapa.mapCenter
                    elegir(Lugar("%.5f, %.5f".format(Locale.US,c.latitude,c.longitude),c.latitude,c.longitude))
                },Modifier.weight(1.25f)){Text(if(editandoInicio)"Fijar origen" else "Fijar destino")}
                Button({guardar()},Modifier.weight(1f),enabled=fin!=null){Text("Guardar")}
            }
        }
    }
    if(buscar) BuscadorLugar(editandoInicio,conectado,recientes,{buscar=false},{elegir(it)},
        {recientes=emptyList();guardarLugares(recientes)},if(editandoInicio && gpsActivo) ({buscar=false;usarGps()}) else null)
}

@Composable
private fun ActividadPrincipal.BuscadorLugar(esInicio:Boolean,conectado:Boolean,lista:List<Lugar>,
    cerrar:()->Unit,elegir:(Lugar?)->Unit,borrar:()->Unit,gps:(()->Unit)?){
    var texto by remember{mutableStateOf("")}
    var resultados by remember{mutableStateOf<List<Lugar>?>(null)}
    var buscando by remember{mutableStateOf(false)}
    val alcance=rememberCoroutineScope()
    var tarea by remember{mutableStateOf<Job?>(null)}
    AlertDialog(onDismissRequest=cerrar,title={Text(if(esInicio)"Origen" else "Destino")},
        text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                OutlinedTextField(texto,{
                    tarea?.cancel();buscando=false;resultados=null;texto=it.take(100)
                },singleLine=true,label={Text("Dirección o lugar")})
                if(!conectado) Text("Sin internet. Usa un nombre o un lugar reciente.")
                if(texto.isNotBlank()){
                    if(conectado) Button({
                        tarea=alcance.launch{
                            buscando=true
                            resultados=withTimeoutOrNull(10000){buscarDireccion(texto.trim())}.orEmpty()
                            buscando=false
                        }
                    },enabled=!buscando){Text(if(buscando)"Buscando…" else "Buscar dirección")}
                    if(resultados?.isEmpty()==true) Text("Sin resultados. Prueba agregando la ciudad.")
                    resultados.orEmpty().forEach{l->TextButton({elegir(l)}){Text(l.nombre)}}
                    TextButton({elegir(Lugar(texto.trim()))}){Text("Usar solo el nombre")}
                } else {
                    if(gps!=null) TextButton(gps){Text("Usar mi ubicación")}
                    if(esInicio) TextButton({elegir(null)}){Text(if(gps!=null)"Tomar GPS al iniciar" else "Quitar origen")}
                    if(lista.isNotEmpty()){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text("Recientes",Modifier.weight(1f))
                            TextButton(borrar){Text("Borrar")}
                        }
                        lista.forEach{l->TextButton({elegir(l)}){Text(l.nombre,maxLines=2,overflow=TextOverflow.Ellipsis)}}
                    }
                }
            }
        },confirmButton={TextButton(cerrar){Text("Elegir en el mapa")}})
}
