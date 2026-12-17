package com.example.viga10

import com.example.viga10.ui.*
import com.example.viga10.model.*
import com.example.viga10.data.*
import com.example.viga10.servicios.*

import android.os.Bundle
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.viga10.data.Historial
import com.example.viga10.interfaz.tema.TemaVigia
import android.content.Intent
import androidx.activity.compose.*
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*

import androidx.activity.result.contract.ActivityResultContracts
import androidx.datastore.preferences.core.Preferences
import org.osmdroid.config.Configuration
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

fun fecha(ms:Long)=SimpleDateFormat("dd MMM · HH:mm",Locale.forLanguageTag("es")).format(Date(ms))
fun km(t:Viaje)="%.2f km".format(t.metros/1000)
val menta=Color(0xff63eed2)
val azulMarino=Color(0xff102639)
@Composable fun Accion(etiqueta:String,accion:()->Unit) {
    Button(accion,Modifier.fillMaxWidth().height(56.dp),shape=RoundedCornerShape(18.dp),
        colors=ButtonDefaults.buttonColors(containerColor=menta,contentColor=azulMarino)){Text(etiqueta,fontSize=17.sp)}
}
@Composable fun Panel(contenido:@Composable ColumnScope.()->Unit) {
    Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surfaceContainer,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=contenido)
    }
}
class ActividadPrincipal:Sesion() {
    var pdf:File?=null
    val descarga=registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if(uri!=null) runCatching { contentResolver.openOutputStream(uri)?.use { salida -> pdf?.inputStream()?.use{ it.copyTo(salida) } } }
            .onFailure { android.widget.Toast.makeText(this,"No se pudo guardar",1).show() }
    }
    override fun onCreate(estadoGuardado:Bundle?) {
        super.onCreate(estadoGuardado)
        Configuration.getInstance().apply {
            userAgentValue="Vigia/1.0 ($packageName)"
            osmdroidBasePath=File(cacheDir,"map")
            osmdroidTileCache=File(osmdroidBasePath,"tiles")
        }
        setContent {
            val inicial by remember { preferenciasGuardadas.data }.collectAsState(initial=null)
            var cargado by remember { mutableStateOf(false) }
            if(!cargado) {
                inicial?.let { LaunchedEffect(Unit){ preferencias=it; cargado=true } }
                return@setContent
            }
            val oscuro=when(preferencias[claveTema]) {1->false;2->true;else->isSystemInDarkTheme()}
            TemaVigia(oscuro) {
                Surface(Modifier.fillMaxSize()){
                    Column(Modifier.safeDrawingPadding()){
                        val pestanas=listOf("Inicio","Historial","Ajustes")
                        BackHandler(pantalla!="Inicio"){
                            when {
                                viaje!=null || pantalla=="Finalizando" -> Unit
                                pantalla=="Cámara" -> salir()
                                pantalla=="Informe" -> pantalla="Historial"
                                else -> pantalla="Inicio"
                            }
                        }
                        val desplazamientoHistorial=rememberLazyListState()
                        val estados=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        val desplazamientoInicio=rememberLazyListState()
                        key(pantalla){
                            val area=Modifier.weight(1f).fillMaxWidth()
                            if(pantalla=="Cámara" && enPrimerPlano && error.isEmpty() && etapa!="Oferta") Camara()
                            if(pantalla=="Cámara" && viaje!=null){
                                PanelViaje(area,requireNotNull(viaje))
                            } else if(pantalla=="Cámara" && diagnostico){
                                PruebaDeteccionOcular(area)
                            } else if(pantalla=="Cámara"){
                                AsistenteCalibracion(area)
                            } else if(pantalla=="Ajustes"){
                                estados.SaveableStateProvider("ajustes"){ PantallaAjustes(area) }
                            } else if(pantalla=="Historial"){
                                estados.SaveableStateProvider("historial"){ ListaViajes(area,desplazamientoHistorial) }
                            } else if(pantalla=="Inicio"){
                                Inicio(area,desplazamientoInicio)
                            } else if(pantalla=="Finalizando"){
                                Column(area,verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                                    CircularProgressIndicator()
                                    Text("Guardando destino GPS…",Modifier.padding(16.dp))
                                }
                            } else if(pantalla=="Ruta"){
                                SelectorRuta(area)
                            } else Column(area.verticalScroll(rememberScrollState()).padding(20.dp),
                                verticalArrangement=Arrangement.spacedBy(15.dp)){
                                Row(verticalAlignment=Alignment.CenterVertically){
                                    if(pantalla=="Informe") TextButton({pantalla="Historial"}){Text("← Atrás")}
                                    Text(if(pantalla=="Cámara") (if(simulacion && !diagnostico && !manual) "Simulación ×120" else "Vigía") else pantalla,
                                        style=MaterialTheme.typography.headlineMedium)
                                }
                                when(pantalla){
                                    "Informe" -> Informe()
                                    else -> {
                                        Text("Activa la cámara para analizar los ojos. La ubicación es opcional.")
                                        Accion("Abrir permisos"){startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:$packageName")))}
                                        TextButton({pantalla="Inicio"}){Text("Volver")}
                                    }
                                }
                            }
                        }
                        if(pantalla in pestanas) NavigationBar(containerColor=MaterialTheme.colorScheme.surfaceContainer){
                            pestanas.forEachIndexed { i,nombre->NavigationBarItem(pantalla==nombre,{pantalla=nombre},
                                { IconoNavegacion(i) },label={Text(nombre)})}
                        }
                    }
                }
            }
        }
    }
    @Composable fun Inicio(area:Modifier,desplazamiento:LazyListState){
        var reintento by rememberSaveable { mutableIntStateOf(0) }
        val historial by remember(reintento){repositorio.historial()}.collectAsState(Historial.Cargando)
        Portada(area,desplazamiento,historial){reintento++}
    }
    @Composable fun FilaViaje(t:Viaje,cantidad:Int,abrir:()->Unit){
        Surface(onClick=abrir,shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surfaceContainer){
            Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    t.nombre?.let{Text(it,style=MaterialTheme.typography.titleMedium)}
                    Text((if(t.simulacion)"SIMULACIÓN · " else "")+fecha(t.inicio),style=MaterialTheme.typography.titleMedium)
                    Text(km(t)+"   ·   "+reloj(t.transcurrido),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if(t.estado!="COMPLETED")"Incompleto" else if(cantidad==0)"Sin eventos" else if(cantidad==1)"1 evento" else "$cantidad eventos",
                        style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
                }
                Text("→",fontSize=24.sp,color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}
