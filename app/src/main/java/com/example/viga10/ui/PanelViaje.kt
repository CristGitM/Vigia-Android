package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal enum class EstadoViaje { CAMARA, CONDUCCION, AVISO, ALARMA, SIN_ROSTRO }

internal fun estadoViaje(lectura:Lectura, sinRostro:Boolean, mostrarCamara:Boolean) = when {
    lectura.alarma -> EstadoViaje.ALARMA
    sinRostro -> EstadoViaje.SIN_ROSTRO
    lectura.duracion>=1000 -> EstadoViaje.AVISO
    mostrarCamara -> EstadoViaje.CAMARA
    else -> EstadoViaje.CONDUCCION
}

private val fondoViaje=Color(0xff06162a)
private val tarjetaViaje=Color(0xff162d45)
private val grisViaje=Color(0xffb8cadd)
private val amarilloViaje=Color(0xffffd068)

@Composable fun Sesion.PanelViaje(area:Modifier,t:Viaje) {
    var mostrar by rememberSaveable(t.id){mutableStateOf(true)}
    var elegido by rememberSaveable(t.id){mutableStateOf(false)}
    LaunchedEffect(t.id,elegido){
        if(!elegido && preferencias[mantenerCamara]!=true){delay(5000);mostrar=false}
    }
    val perdido=t.estado=="INTERRUPTED" || error.isNotEmpty() || !enPrimerPlano
    val estado=estadoViaje(lectura,perdido,mostrar)
    val alarma=estado==EstadoViaje.ALARMA
    val aviso=estado==EstadoViaje.AVISO
    val posicion=punto?.takeIf{instante-it.tiempo<15000}
    val acento=when {
        perdido->grisViaje
        aviso->amarilloViaje
        else->menta
    }
    Surface(area,color=if(alarma) Color(0xffa4142d) else fondoViaje,contentColor=Color.White){
        Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxSize().padding(horizontal=18.dp)){
            Row(Modifier.fillMaxWidth().heightIn(min=60.dp),verticalAlignment=Alignment.CenterVertically){
                Simbolo(Icono.Logotipo,if(alarma) Color.White else menta,38.dp)
                Text("Vigía",Modifier.weight(1f).padding(start=6.dp),style=MaterialTheme.typography.titleLarge)
                Text(when{t.simulacion->"SIMULACIÓN ×120";preferencias[claveGps]==false || !permitido(android.Manifest.permission.ACCESS_COARSE_LOCATION)->"GPS desactivado";posicion==null->"Buscando GPS";else->"GPS activo"},
                    style=MaterialTheme.typography.labelMedium,color=if(alarma) Color.White else grisViaje)
                if(!alarma) IconToggleButton(mostrar,{mostrar=it;elegido=true},
                    Modifier.semantics{contentDescription=if(mostrar)"Ocultar vista previa" else "Mostrar vista previa"}){
                    Box(contentAlignment=Alignment.Center){
                        Simbolo(Icono.Ojo,Color.White)
                        if(!mostrar) Canvas(Modifier.size(24.dp)){
                            drawLine(Color.White,androidx.compose.ui.geometry.Offset.Zero,
                                androidx.compose.ui.geometry.Offset(size.width,size.height),2.dp.toPx())
                        }
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f).widthIn(max=520.dp).fillMaxWidth()){
                val alto=maxHeight
                key(alarma){
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min=alto).padding(vertical=8.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp,Alignment.CenterVertically)){
                        if(alarma){
                            AlarmaOcular(perdido,lectura.cerrado){reiniciarEscaneo()}
                        }else{
                            val titulo=when {
                                error.isNotEmpty()->"Cámara interrumpida"
                                perdido->"Rostro no detectado"
                                aviso->"Cierre ocular detectado"
                                instante<reinicioHasta->"Escaneo reiniciado"
                                else->"Monitoreo activo"
                            }
                            val imagen=if(mostrar) fotograma?.imagen else null
                            val diametro=if(mostrar) (alto*.32f).coerceIn(100.dp,205.dp) else 92.dp
                            if(alto>360.dp || mostrar) Box(Modifier.size(diametro)
                                .border(3.dp,acento,CircleShape).padding(7.dp).clip(CircleShape)
                                .background(acento.copy(alpha=.09f)),contentAlignment=Alignment.Center){
                                if(imagen!=null) Image(imagen.asImageBitmap(),"Vista frontal",Modifier.fillMaxSize().scale(-1f,1f),contentScale=ContentScale.Crop)
                                else Simbolo(Icono.Ojo,acento,50.dp)
                            }
                            Text(titulo,Modifier.semantics{liveRegion=LiveRegionMode.Polite},color=acento,
                                style=MaterialTheme.typography.titleLarge,textAlign=TextAlign.Center)
                            if(perdido){
                                Text("El viaje continúa. Revisa la iluminación y el soporte al estacionar.",textAlign=TextAlign.Center)
                                if(error.isNotEmpty()) Accion("Reintentar cámara"){error=""}
                            }
                            Column(horizontalAlignment=Alignment.CenterHorizontally){
                                Text(reloj(t.transcurrido),fontSize=43.sp,lineHeight=50.sp,fontWeight=FontWeight.Bold)
                                Text("Tiempo de viaje",color=grisViaje)
                            }
                            IndicadoresViaje(posicion?.velocidad,t.metros,totalAlarmas)
                            if(preferencias[descanso]!=false){
                                if(instante<avisoDescansoHasta) Text("Es hora de hacer una pausa en un lugar seguro.",color=amarilloViaje,textAlign=TextAlign.Center)
                                else DescansoViaje((proximoDescanso-t.transcurrido).coerceIn(0L,preferencias.intervaloMs()),preferencias.intervaloMs())
                            }
                        }
                    }
                }
            }
            FinalizarViaje { salir() }
        }
    }
}

@Composable private fun AlarmaOcular(perdido:Boolean,cerrado:Boolean,reiniciar:()->Unit){
    Text("¡ALERTA!",Modifier.semantics{liveRegion=LiveRegionMode.Assertive},
        fontSize=40.sp,lineHeight=46.sp,fontWeight=FontWeight.Bold)
    Text(when{perdido->"Seguimiento interrumpido";cerrado->"Ojos cerrados";else->"Comprobando apertura ocular"},
        textAlign=TextAlign.Center,style=MaterialTheme.typography.titleLarge)
    Text("Detente en un lugar seguro.",textAlign=TextAlign.Center,fontSize=19.sp)
    Button(reiniciar,Modifier.fillMaxWidth().heightIn(min=94.dp),shape=RoundedCornerShape(22.dp),
        colors=ButtonDefaults.buttonColors(containerColor=Color.White,contentColor=Color(0xff90122a))){
        Text("Reiniciar escaneo",style=MaterialTheme.typography.titleLarge,textAlign=TextAlign.Center)
    }
}

@Composable private fun IndicadoresViaje(velocidad:Float?,metros:Double,alarmas:Int){
    Surface(color=tarjetaViaje,shape=RoundedCornerShape(22.dp)){
        Row(Modifier.fillMaxWidth().padding(vertical=18.dp),verticalAlignment=Alignment.CenterVertically){
            val valores=listOf((velocidad?.roundToInt()?.toString()?:"—") to "km/h",
                ("%.1f".format(metros/1000)) to "km",alarmas.toString() to "Alarmas")
            valores.forEachIndexed{i,(valor,etiqueta)->
                if(i>0) VerticalDivider(Modifier.height(36.dp),color=grisViaje.copy(alpha=.25f))
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                    Text(valor,color=Color.White,style=MaterialTheme.typography.titleLarge)
                    Text(etiqueta,color=grisViaje,style=MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable private fun DescansoViaje(restante:Long,intervalo:Long){
    val minutos=(restante+59999)/60000
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text("Próximo descanso",Modifier.weight(1f),color=grisViaje)
        Text("${minutos/60} h ${minutos%60} min",color=menta)
    }
    LinearProgressIndicator(progress={1f-restante/intervalo.toFloat()},modifier=Modifier.fillMaxWidth(),color=menta,trackColor=tarjetaViaje)
}

@Composable private fun FinalizarViaje(finalizar:()->Unit){
    var presionado by remember { mutableStateOf(false) }
    val progreso=remember{Animatable(0f)}
    LaunchedEffect(presionado){
        progreso.snapTo(0f)
        if(presionado){
            val inicio=ahora()
            while(ahora()-inicio<2000){
                progreso.snapTo(((ahora()-inicio)/2000f).coerceIn(0f,1f))
                delay(20)
            }
            if(presionado) finalizar()
        }
    }
    Box(Modifier.padding(vertical=12.dp).widthIn(max=520.dp).fillMaxWidth().heightIn(min=70.dp)
        .clip(RoundedCornerShape(20.dp)).background(tarjetaViaje)
        .pointerInput(Unit){detectTapGestures(onPress={presionado=true;try{tryAwaitRelease()}finally{presionado=false}})},
        contentAlignment=Alignment.Center){
        Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Text("Finalizar viaje",style=MaterialTheme.typography.titleMedium)
            Text(if(presionado)"Mantén presionado…" else "Mantén presionado 2 s",style=MaterialTheme.typography.bodySmall,color=grisViaje)
        }
        if(presionado) LinearProgressIndicator(progress={progreso.value},modifier=Modifier.fillMaxWidth().align(Alignment.BottomCenter),color=menta)
    }
}

@Preview(widthDp=360)
@Composable private fun VistaIndicadores(){IndicadoresViaje(45f,12500.0,2)}
