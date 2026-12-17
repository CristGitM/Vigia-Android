package com.example.viga10.ui
import com.example.viga10.R

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.viga10.data.Historial
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.example.viga10.interfaz.tema.TemaVigia

@Composable fun IconoNavegacion(indice:Int) {
    val color=LocalContentColor.current
    Canvas(Modifier.size(24.dp)){
        scale(size.width/24f,size.height/24f,Offset.Zero) {
            val trazo=Stroke(1.9f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            when(indice){
                0->drawPath(Path().apply{moveTo(3f,10f);lineTo(12f,3f);lineTo(21f,10f);lineTo(21f,21f);lineTo(15f,21f);lineTo(15f,14f);lineTo(9f,14f);lineTo(9f,21f);lineTo(3f,21f);close()},color,style=trazo)
                1->{drawCircle(color,9f,Offset(12f,12f),style=trazo);drawPath(Path().apply{moveTo(12f,7f);lineTo(12f,12f);lineTo(16f,14f)},color,style=trazo)}
                else->for(i in 0..2){
                    val y=5f+i*7f
                    val x=if(i==1) 16f else 8f
                    drawLine(color,Offset(2f,y),Offset(x-3,y),2f)
                    drawLine(color,Offset(x+3,y),Offset(22f,y),2f)
                    drawCircle(color,2.7f,Offset(x,y),style=trazo)
                }
            }
        }
    }
}

internal fun escena(hora:Int) = when(hora) {
    in 5..8 -> 0
    in 9..16 -> 1
    in 17..18 -> 2
    else -> 3
}

@Composable private fun Costa(hora:Int) {
    val atlas=ImageBitmap.imageResource(R.drawable.costa)
    val indice=escena(hora)
    Canvas(Modifier.fillMaxWidth().heightIn(max=315.dp).aspectRatio(1.5f)){
        val w=atlas.width/2
        val h=atlas.height/2
        drawImage(atlas,srcOffset=IntOffset(indice%2*w+1,indice/2*h+1),
            srcSize=IntSize(w-2,h-2),dstSize=IntSize(size.width.toInt(),size.height.toInt()))
        drawRect(Brush.verticalGradient(0f to azulMarino,.34f to Color.Transparent,1f to Color.Transparent))
    }
}

internal enum class Icono { Logotipo, Ojo, Ubicacion, Carretera, Campana, Reproducir }

@Composable internal fun Simbolo(icono:Icono,color:Color,lado:Dp=26.dp) {
    Canvas(Modifier.size(lado)) {
        scale(size.width/24,size.height/24,Offset.Zero) {
            val linea=Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            fun trazado(contenido:Path.()->Unit)=drawPath(Path().apply(contenido),color,style=linea)
            fun carretera(){
                trazado { moveTo(4f,20f);lineTo(9f,6f);lineTo(15f,6f);lineTo(20f,20f) }
                trazado { moveTo(12f,10f);lineTo(12f,11f);moveTo(12f,15f);lineTo(12f,18f) }
            }
            when(icono){
                Icono.Logotipo -> {
                    trazado{moveTo(4f,16f);lineTo(1f,13f);quadraticTo(12f,-3f,23f,13f);lineTo(20f,16f)}
                    scale(.74f,.85f,Offset(12f,18f)){carretera()}
                }
                Icono.Ojo -> {
                    trazado { moveTo(2f,12f);quadraticTo(12f,-2f,22f,12f);quadraticTo(12f,26f,2f,12f) }
                    drawCircle(color,3.6f,Offset(12f,12f),style=linea)
                }
                Icono.Ubicacion -> {
                    trazado { moveTo(12f,22f);cubicTo(-12f,-3f,36f,-3f,12f,22f) }
                    drawCircle(color,2.7f,Offset(12f,10f),style=linea)
                }
                Icono.Carretera -> carretera()
                Icono.Campana -> {
                    trazado {moveTo(4f,18f);lineTo(20f,18f);lineTo(18f,14f);lineTo(18f,10f)
                        cubicTo(18f,1f,6f,1f,6f,10f);lineTo(6f,14f);close()}
                    trazado {moveTo(10f,21f);quadraticTo(12f,23f,14f,21f);moveTo(12f,3f);lineTo(12f,2f)}
                }
                Icono.Reproducir -> drawPath(Path().apply{moveTo(5f,2f);lineTo(21f,12f);lineTo(5f,22f);close()},color)
            }
        }
    }
}

@Composable private fun TarjetaInicio(hora:Int,simulacion:Boolean,calibrar:()->Unit,iniciar:()->Unit) {
    Box {
        Column(Modifier.padding(bottom=30.dp).background(azulMarino)) {
            Row(Modifier.fillMaxWidth().padding(18.dp,12.dp,18.dp,6.dp),verticalAlignment=Alignment.CenterVertically){
                Simbolo(Icono.Logotipo,menta,46.dp)
                Spacer(Modifier.width(8.dp))
                Text("Vigía",Modifier.weight(1f),color=Color.White,fontWeight=FontWeight.Bold,fontSize=33.sp)
                OutlinedIconButton(calibrar,Modifier.size(46.dp).semantics{contentDescription="Calibrar mis ojos"},
                    border=BorderStroke(1.dp,Color.White.copy(alpha=.7f))){
                    Simbolo(Icono.Ojo,Color.White)
                }
            }
            Text(if(simulacion)"Simulación ×120" else "¿Listo para salir?",
                Modifier.padding(horizontal=20.dp),color=Color.White,style=MaterialTheme.typography.headlineMedium)
            Costa(hora)
        }
        Button(iniciar,Modifier.align(Alignment.BottomCenter).padding(horizontal=18.dp).fillMaxWidth().heightIn(min=62.dp),
            shape=MaterialTheme.shapes.medium,colors=ButtonDefaults.buttonColors(containerColor=menta,contentColor=azulMarino),
            elevation=ButtonDefaults.buttonElevation(4.dp)){
            Simbolo(Icono.Reproducir,azulMarino,21.dp)
            Spacer(Modifier.width(12.dp))
            Text(if(simulacion)"Iniciar simulación" else "Iniciar viaje",style=MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable private fun ActividadHoy(distancia:String,tiempo:String,alertas:String) {
    Column(Modifier.padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("Actividad de hoy",style=MaterialTheme.typography.titleLarge)
        Surface(color=MaterialTheme.colorScheme.surfaceContainer,shape=MaterialTheme.shapes.medium,shadowElevation=1.dp){
            Row(Modifier.fillMaxWidth().padding(vertical=16.dp),verticalAlignment=Alignment.CenterVertically){
                listOf("Distancia" to distancia,"Tiempo" to tiempo,"Alertas" to alertas).forEachIndexed { i,(nombre,valor)->
                    if(i>0) VerticalDivider(Modifier.height(54.dp))
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary){
                            if(i==1) IconoNavegacion(1) else Simbolo(if(i==0)Icono.Carretera else Icono.Campana,LocalContentColor.current)
                        }
                        Text(valor,style=MaterialTheme.typography.titleMedium)
                        Text(nombre,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable fun ActividadPrincipal.Portada(area:Modifier,desplazamiento:LazyListState,historial:Historial,reintento:()->Unit){
    val horaLocal by produceState(LocalDateTime.now()){
        while(true){
            value=LocalDateTime.now()
            delay(60000L-System.currentTimeMillis()%60000L)
        }
    }
    val dia=horaLocal.toLocalDate()
    val viajes=(historial as? Historial.Listo)?.viajes.orEmpty()
    val hoy=remember(viajes,dia){
        val zona=ZoneId.systemDefault()
        val inicioDia=dia.atStartOfDay(zona).toInstant().toEpochMilli()
        val fin=dia.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
        viajes.filter{!it.simulacion && it.inicio in inicioDia until fin}
    }
    val total=when {
        hoy.isEmpty()->"0"
        else->{
            val cantidades=remember(hoy){
                combine(hoy.map{repositorio.alertas(it.id)}){ grupos->
                    grupos.sumOf { lista->lista.count{it.nivel=="Alarma" || it.nivel=="Aviso"} }
                }
            }
            val cantidad by cantidades.collectAsState(-1)
            if(cantidad<0)"…" else cantidad.toString()
        }
    }
    val minutos=hoy.sumOf{it.transcurrido}/60000
    LazyColumn(area,state=desplazamiento,contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        item("iniciar"){ TarjetaInicio(horaLocal.hour,simulacion,{solicitar("cal")},{solicitar()}) }
        if(!simulacion) item("destino"){
            Surface(onClick={pantalla="Ruta"},modifier=Modifier.padding(horizontal=18.dp),shape=MaterialTheme.shapes.medium,
                color=MaterialTheme.colorScheme.surfaceContainer,shadowElevation=1.dp){
                Row(Modifier.fillMaxWidth().padding(16.dp,12.dp),verticalAlignment=Alignment.CenterVertically){
                    Simbolo(Icono.Ubicacion,MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(horizontal=12.dp)){
                        Text(destino.ifBlank{"Añadir destino"},style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(origen.ifBlank{if(destino.isBlank())"Opcional" else if(preferencias[claveGps]!=false) "Desde tu ubicación" else "Origen sin definir"},maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›",fontSize=28.sp)
                }
            }
        }
        item("activity"){
            when(historial){
                Historial.Cargando->LinearProgressIndicator(Modifier.fillMaxWidth())
                Historial.Fallido->TextButton(reintento){Text("Error al cargar la actividad · Reintentar")}
                is Historial.Listo->ActividadHoy("%.1f km".format(hoy.sumOf{it.metros}/1000),
                    if(minutos<60)"$minutos min" else "${minutos/60} h ${minutos%60} min",total)
            }
        }
        if(viajes.isNotEmpty())item("recent"){
            Text("Últimos viajes",Modifier.padding(horizontal=18.dp),style=MaterialTheme.typography.titleLarge)
        }
        items(viajes.take(3),key={it.id}){viaje->
            val eventos by remember(viaje.id){repositorio.alertas(viaje.id)}.collectAsState(emptyList())
            Box(Modifier.padding(horizontal=18.dp)){ FilaViaje(viaje,eventos.size){seleccionado=viaje;pantalla="Informe"} }
        }
        item("privacy"){
            Text("La cámara analiza tus ojos sin guardar fotos. Puedes viajar sin GPS.",Modifier.padding(horizontal=18.dp),
                style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(widthDp=360,showBackground=true)
@Composable private fun VistaAtardecer(){TemaVigia(false){TarjetaInicio(18,false,{},{})}}
@Preview(widthDp=320,showBackground=true)
@Composable private fun VistaNoche(){TemaVigia(true){TarjetaInicio(22,false,{},{})}}
