package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

@Composable fun Sesion.PruebaDeteccionOcular(area:Modifier){
    var completa by rememberSaveable{mutableStateOf(false)}
    var ventana by rememberSaveable{mutableStateOf("")}
    BackHandler(completa){completa=false}
    val f=fotograma.takeIf{error.isEmpty()}
    val ojos=if(ajustes.usarGeometria)f?.indiceOcular else f?.parpadeo
    val gesto=gestoActual(ojos,ajustes,lectura.alarma)
    val accionReinicio={
        reiniciarPrueba()
        android.widget.Toast.makeText(this,"Prueba reiniciada",0).show()
    }
    BoxWithConstraints(area){
        val altura=maxHeight
        val ancho=maxWidth
        val horizontal=ancho>altura
        val visor:@Composable (Modifier)->Unit={espacio->
            VisorOcular(espacio,f,gesto,completa,puntosVisibles,
                {puntosVisibles=!puntosVisibles},{completa=!completa},error.isNotEmpty(),{error=""},accionReinicio)
        }
        val controles:@Composable ColumnScope.()->Unit={
            Row(verticalAlignment=Alignment.CenterVertically){
                TextButton({salir()}){Text("← Volver")}
                Text("Prueba de detección",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                IconButton({ventana="ayuda"},Modifier.semantics{contentDescription="Cómo realizar la prueba"}){
                    Text("ⓘ",fontSize=24.sp)
                }
            }
            if(!horizontal) visor(Modifier.fillMaxWidth().height(altura*.57f))
            Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                Text("Cierre estimado",style=MaterialTheme.typography.titleMedium)
                BarraOcular("Izquierdo",f?.parpadeo?.izquierdo)
                BarraOcular("Derecho",f?.parpadeo?.derecho)
                MarcadoresPrueba(conteoPrueba,lectura.duracion)
                if(gesto!=Gesto.ALARMA) Accion("Reiniciar prueba",accionReinicio)
                TextButton({ventana="ajustes"},Modifier.fillMaxWidth()){Text("Opciones avanzadas   ›")}
            }
        }
        when{
            completa->visor(Modifier.fillMaxSize())
            horizontal->Row(Modifier.fillMaxSize()){
                visor(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),content=controles)
            }
            else->Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),content=controles)
        }
    }
    if(ventana=="ayuda"){
        AlertDialog(onDismissRequest={ventana=""},title={Text("Cómo realizar la prueba")},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Text("Solo con el vehículo estacionado.\n\n1. Centra el rostro con buena luz.\n\n2. Parpadea y guiña cada ojo por separado.\n\n3. Cierra ambos ojos durante más de %.1f segundos para activar la alarma.\n\n4. Abre ambos ojos durante 2 segundos o reinicia la prueba.".format(ajustes.espera/1000f))
                Text("\nLas barras muestran la estimación del modelo. La prueba no registra viajes ni modifica tu calibración.")
                if(preferencias[claveSonido]==false)Text("\nEl sonido está desactivado en Ajustes.")
            }
        },confirmButton={TextButton({ventana=""}){Text("Entendido")}})
    }
    if(ventana=="ajustes") OpcionesPrueba{ventana=""}
}

@Composable private fun VisorOcular(espacio:Modifier,f:Fotograma?,gesto:Gesto,completa:Boolean,
    puntos:Boolean,alternar:()->Unit,ampliar:()->Unit,error:Boolean,reintentar:()->Unit,reiniciar:()->Unit){
    val color=when(gesto){
        Gesto.AUSENTE->Color.LightGray
        Gesto.ABIERTOS->menta
        Gesto.ALARMA->Color(0xffff7777)
        Gesto.AMBOS->Color(0xffffab62)
        else->Color(0xffffd46a)
    }
    val forma=RoundedCornerShape(if(completa)0.dp else 24.dp)
    Box(espacio.padding(if(completa)0.dp else 10.dp).clip(forma).background(azulMarino).border(2.dp,color,forma)){
        if(error) Button(reintentar,Modifier.align(Alignment.Center)){Text("Reintentar cámara")}
        else if(f==null) CircularProgressIndicator(Modifier.align(Alignment.Center),color=menta)
        else Image(f.imagen.asImageBitmap(),"Vista frontal",Modifier.fillMaxSize().scale(-1f,1f),
            contentScale=if(completa) ContentScale.Fit else ContentScale.Crop)
        Box(Modifier.fillMaxWidth().height(85.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.75f),Color.Transparent))))
        Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically){
            Text(if(f==null)"Cámara" else "●  En vivo",Modifier.weight(1f),color=Color.White,style=MaterialTheme.typography.labelLarge)
            TextButton(alternar){Text(if(puntos)"Ocultar puntos" else "Ver puntos",color=Color.White)}
            IconButton(ampliar,Modifier.semantics{contentDescription=if(completa)"Reducir cámara" else "Ampliar cámara"}){
                Text(if(completa)"×" else "⛶",fontSize=26.sp,color=Color.White)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Surface(shape=RoundedCornerShape(30.dp),color=color,contentColor=azulMarino){
                Text(if(error)"Cámara no disponible" else if(f==null)"Preparando cámara…" else gesto.mensaje,
                    Modifier.padding(17.dp,9.dp),style=MaterialTheme.typography.titleMedium)
            }
            if(completa || gesto==Gesto.ALARMA){
                FilledTonalButton(reiniciar){Text("Reiniciar prueba")}
            }
        }
    }
}

@Composable private fun BarraOcular(nombre:String,valor:Float?){
    val nivel by animateFloatAsState((valor?:0f).coerceIn(0f,1f),tween(75),label=nombre)
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Text(nombre,Modifier.widthIn(min=78.dp),style=MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(progress={nivel},modifier=Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(8.dp)),
            trackColor=MaterialTheme.colorScheme.outlineVariant)
        Text(if(valor==null)"—" else "${(valor*100).roundToInt()} %",style=MaterialTheme.typography.labelLarge)
    }
}

@Composable private fun MarcadoresPrueba(conteo:ConteoPrueba,duracion:Long){
    Surface(color=azulMarino,contentColor=Color.White,shape=MaterialTheme.shapes.medium){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp)){
            listOf("Parpadeos" to conteo.parpadeos.toString(),"Cierre" to "%.2f s".format(duracion/1000f),
                "Alarmas" to conteo.alarmas.toString()).forEach{(nombre,valor)->
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                    Text(valor,style=MaterialTheme.typography.titleMedium,color=menta)
                    Text(nombre,style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable private fun Sesion.OpcionesPrueba(cerrar:()->Unit){
    var geometria by rememberSaveable{mutableStateOf(ajustes.usarGeometria)}
    var izquierdo by rememberSaveable{mutableFloatStateOf(ajustes.l)}
    var derecho by rememberSaveable{mutableFloatStateOf(ajustes.r)}
    var espera by rememberSaveable{mutableLongStateOf(ajustes.espera)}
    fun metodo(ear:Boolean){
        geometria=ear
        val perfilActual=preferencias[perfil]?.split(",")?.mapNotNull{it.toFloatOrNull()}
        izquierdo=if(ear)perfilActual?.getOrNull(2)?:.20f else configuracion().l
        derecho=if(ear)perfilActual?.getOrNull(3)?:.20f else configuracion().r
    }
    AlertDialog(onDismissRequest=cerrar,title={Text("Opciones avanzadas")},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            Text("Solo para esta prueba. Aplicar reinicia los contadores.")
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                FilterChip(!geometria,{metodo(false)},{Text("Gestos faciales")})
                FilterChip(geometria,{metodo(true)},{Text("EAR")})
            }
            Text(if(geometria)"EAR mide la apertura. Un valor menor indica más cierre." else "Una puntuación mayor indica más cierre.")
            Text("Umbral izquierdo / derecho   %.2f / %.2f".format(izquierdo,derecho))
            Slider((izquierdo+derecho)/2,{izquierdo=it;derecho=it},valueRange=if(geometria).01f.. .6f else .01f.. .99f)
            Text("Mover el control iguala ambos umbrales.",style=MaterialTheme.typography.bodySmall)
            Text("Alarma a los %.1f s".format(espera/1000f))
            Slider(espera.toFloat(),{espera=it.roundToInt().toLong()},valueRange=500f..3000f,steps=24)
            Text("Rendimiento · ${fotograma?.fotogramasPorSegundo?:0} fotogramas/s")
            TextButton({metodo(false);espera=1500}){Text("Restablecer valores")}
        }
    },confirmButton={TextButton({reiniciarPrueba(Ajustes(geometria,izquierdo,derecho,espera));cerrar()}){Text("Aplicar")}},
        dismissButton={TextButton(cerrar){Text("Cancelar")}})
}

@Preview(widthDp=340)
@Composable private fun VistaMarcadores(){MarcadoresPrueba(ConteoPrueba(12,2),1350)}
