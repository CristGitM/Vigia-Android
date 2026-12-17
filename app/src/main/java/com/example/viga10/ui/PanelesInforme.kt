package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun ActividadPrincipal.ResumenInteractivo(r:ResumenViaje){
    val t=r.viaje
    var lista by rememberSaveable(t.id){mutableStateOf(false)}
    var estadisticas by rememberSaveable(t.id){mutableStateOf(false)}
    var grande by rememberSaveable(t.id){mutableStateOf(false)}
    var foco by rememberSaveable(t.id){mutableStateOf<String?>(null)}
    var elegido by rememberSaveable(t.id){mutableStateOf<String?>(null)}
    val desplazamiento=rememberLazyListState()
    val evento=r.eventos.find{it.id==elegido}
    val alcance=rememberCoroutineScope()
    fun abrirMapa(id:String?){foco=id;grande=true;elegido=null;lista=false}
    Surface(color=azulMarino,contentColor=Color.White,shape=MaterialTheme.shapes.large){
        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text((if(t.simulacion)"SIMULACIÓN   ·   " else "")+fecha(t.inicio),style=MaterialTheme.typography.labelLarge)
            t.nombre?.let{Text(it,style=MaterialTheme.typography.titleLarge)}
            Text(r.titulo,style=MaterialTheme.typography.titleLarge,color=when{
                r.alarmas>0->Color(0xffff918d)
                r.avisos>0->Color(0xffffd068)
                r.cobertura<90 || t.estado!="COMPLETED"->Color.LightGray
                else->menta
            })
        }
    }
    if(r.datos.puntos.isNotEmpty() || r.ubicados.isNotEmpty()){
        Box{
            MapaInforme(r,false,null){elegido=it}
            FilledTonalButton({abrirMapa(null)},Modifier.align(Alignment.TopEnd).padding(6.dp)){Text("Ampliar")}
        }
        Text("Origen (O) · Destino (D) · Alarmas en rojo",style=MaterialTheme.typography.bodySmall)
        if(r.datos.puntos.isNotEmpty() && t.inicioReloj!=null && (r.origenGps==null || r.destinoGps==null))
            Text(when {
                r.origenGps==null && r.destinoGps==null -> "Sin señal GPS al iniciar y finalizar"
                r.origenGps==null -> "Sin señal GPS al iniciar"
                else -> "Sin ubicación al finalizar"
            },style=MaterialTheme.typography.bodySmall)
        if(r.alarmas>0) Text("${r.ubicados.count{it.numero!=null}} de ${r.alarmas} alarmas con ubicación GPS",style=MaterialTheme.typography.bodyMedium)
    }else Text("Sin recorrido GPS")
    val ruta=listOf(t.origen,t.destino).filter{it.isNotBlank()}
    if(ruta.isNotEmpty()) Text("Ruta prevista · "+ruta.joinToString(" → "))
    Panel{
        Row(Modifier.fillMaxWidth()){
            listOf("Distancia" to if(r.datos.puntos.size<2)"—" else km(t),"Duración" to reloj(t.transcurrido),"Promedio" to r.promedio).forEach{(nombre,valor)->
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                    Text(valor,style=MaterialTheme.typography.labelLarge)
                    Text(nombre,style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    Panel{
        Text("Monitoreo ocular",style=MaterialTheme.typography.titleMedium)
        Row(verticalAlignment=Alignment.CenterVertically){
            Column(horizontalAlignment=Alignment.CenterHorizontally){
                Box(contentAlignment=Alignment.Center){
                    CircularProgressIndicator(progress={r.cobertura/100f},modifier=Modifier.size(80.dp),strokeWidth=7.dp,
                        trackColor=MaterialTheme.colorScheme.outlineVariant)
                    Text("${r.cobertura} %",style=MaterialTheme.typography.titleMedium)
                }
                Text("Cobertura",style=MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(24.dp))
            Column(Modifier.weight(1f)){
                Dato("Alarmas",r.alarmas.toString())
                Dato("Avisos",r.avisos.toString())
                Dato("Reinicios",r.reinicios.toString())
            }
        }
        HorizontalDivider()
        TextButton({lista=true},Modifier.fillMaxWidth()){Text("Eventos del viaje (${r.eventos.size})    ›")}
        TextButton({estadisticas=true},Modifier.fillMaxWidth()){Text("Más estadísticas    ›")}
    }
    Text(r.consejo,style=MaterialTheme.typography.bodyMedium)
    if(lista) ModalBottomSheet(onDismissRequest={lista=false},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
        Row(Modifier.padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically){
            Text("Eventos del viaje",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
            TextButton({lista=false}){Text("Cerrar")}
        }
        LazyColumn(state=desplazamiento,modifier=Modifier.fillMaxWidth().heightIn(max=490.dp).navigationBarsPadding(),contentPadding=PaddingValues(16.dp)){
            if(r.eventos.isEmpty()) item{Text("No se registraron eventos en este viaje.")}
            items(r.eventos,key={it.id}){e->
                Row(Modifier.fillMaxWidth().clickable{elegido=e.id}.padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(12.dp).background(colorEvento(e),CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)){
                        Text(e.titulo,style=MaterialTheme.typography.titleMedium)
                        Text(e.hora+"   "+e.dato,style=MaterialTheme.typography.bodyMedium)
                        e.alerta?.evaluacion?.let{Text("¿Correcta? $it",color=MaterialTheme.colorScheme.primary)}
                    }
                    Text("›",fontSize=24.sp)
                }
                HorizontalDivider()
            }
        }
    }
    if(estadisticas) Dialog({estadisticas=false}){
        Panel{
            Column(Modifier.verticalScroll(rememberScrollState())){
                Text("Estadísticas",style=MaterialTheme.typography.titleLarge)
                r.estadisticas.forEach{Dato(it.first,it.second)}
                Text("La cobertura indica cuánto tiempo se pudieron observar tus ojos.",style=MaterialTheme.typography.bodySmall)
                TextButton({estadisticas=false}){Text("Cerrar")}
            }
        }
    }
    if(grande) Dialog({grande=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.fillMaxSize()){
            Column(Modifier.safeDrawingPadding().padding(12.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Recorrido",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                    TextButton({grande=false}){Text("Cerrar")}
                }
                Box(Modifier.weight(1f)){MapaInforme(r,true,foco){elegido=it}}
                Text("I  Inicio   ·   F  Fin   ·   Rojo  Alarma",style=MaterialTheme.typography.bodySmall)
                Text("Amarillo  Aviso   ·   Azul  Reinicio",style=MaterialTheme.typography.bodySmall)
                if(r.ubicados.isNotEmpty()) LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    items(r.ubicados,key={it.id}){e->FilterChip(foco==e.id,{foco=e.id;elegido=e.id},{Text(e.titulo+" · "+e.hora)})}
                }
            }
        }
    }
    if(evento!=null){
        val a=evento.alerta
        AlertDialog(onDismissRequest={elegido=null},title={Text(evento.titulo)},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Dato(if(t.simulacion)"Tiempo simulado" else "Hora",evento.hora)
                if(evento.dato.isNotBlank())Dato("Duración",evento.dato)
                a?.velocidad?.let{Dato("Velocidad","%.0f km/h".format(it))}
                if(a!=null && !evento.localizado)Text("Sin ubicación GPS")
                if(evento.numero!=null && a!=null){
                    HorizontalDivider(Modifier.padding(vertical=10.dp))
                    Text("¿Fue correcta esta alarma?",style=MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        listOf("Sí","No","No sé").forEach{respuesta->
                            FilterChip(a.evaluacion==respuesta,{
                                alcance.launch {
                                    runCatching{repositorio.evaluar(a.id,respuesta)}.onFailure{
                                        android.widget.Toast.makeText(this@ResumenInteractivo,"No se guardó la respuesta",1).show()
                                    }
                                }
                            },{Text(respuesta)})
                        }
                    }
                    Text(when(a.evaluacion){
                        "No"->"Marcada como falsa alarma."
                        null->"Opcional. Puedes cambiar tu respuesta."
                        else->"Respuesta guardada."
                    },style=MaterialTheme.typography.bodySmall)
                }
            }
        },confirmButton={TextButton({elegido=null}){Text("Cerrar")}},
        dismissButton={if(evento.localizado)TextButton({abrirMapa(evento.id)}){Text("Ver en el mapa")}})
    }
}

@Composable private fun Dato(nombre:String,valor:String){
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text(nombre,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
        Text(valor,style=MaterialTheme.typography.labelLarge)
    }
}
