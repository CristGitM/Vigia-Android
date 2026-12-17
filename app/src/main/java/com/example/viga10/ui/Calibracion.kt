package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.example.viga10.interfaz.tema.TemaVigia

internal const val PAUSA_GUIA=850L
internal fun duracionMuestra(etapa:String)=if(etapa=="Abiertos") 3000L else 2000L
internal fun segundosRestantes(etapa:String,tiempo:Long)=
    (duracionMuestra(etapa)-(tiempo-PAUSA_GUIA).coerceAtLeast(0)).coerceAtLeast(0).let{(it+999)/1000}

private val noche=Color(0xff06162a)
private val pizarra=Color(0xff213654)
private val ambar=Color(0xffffca64)

@Composable fun Sesion.AsistenteCalibracion(area:Modifier){
    val estado=if(error.isNotEmpty()) "Error" else etapa
    val visible=fotograma?.centrado==true && fotograma?.parpadeo!=null
    val tiempo=(instante-desde).coerceAtLeast(0)
    Surface(modifier=area,color=noche,contentColor=Color.White){
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            Row(Modifier.fillMaxWidth().padding(16.dp,6.dp),verticalAlignment=Alignment.CenterVertically){
                Simbolo(Icono.Logotipo,menta,42.dp)
                Text("Vigía",Modifier.weight(1f).padding(start=8.dp),style=MaterialTheme.typography.headlineMedium)
                IconButton({salir()},Modifier.semantics{contentDescription="Cerrar asistente"}){
                    Canvas(Modifier.size(19.dp)){
                        drawLine(Color.White,Offset.Zero,Offset(size.width,size.height),2.dp.toPx(),StrokeCap.Round)
                        drawLine(Color.White,Offset(size.width,0f),Offset(0f,size.height),2.dp.toPx(),StrokeCap.Round)
                    }
                }
            }
            AnimatedContent(estado,modifier=Modifier.weight(1f),
                transitionSpec={fadeIn(tween(220)) togetherWith fadeOut(tween(110))},label="Paso de calibración"){ paso->
                BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
                    val alto=maxHeight
                    Column(Modifier.widthIn(max=470.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .heightIn(min=alto).padding(18.dp,8.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterVertically)){
                        if(paso=="Preparación" || paso=="Abiertos" || paso=="Cerrados"){
                            val numero=when(paso){"Preparación"->1;"Abiertos"->2;else->3}
                            SuperficieGuia {
                                Text(if(calibrando)"PASO $numero DE 3" else "PREPARACIÓN",letterSpacing=1.5.sp,
                                    style=MaterialTheme.typography.labelMedium)
                            }
                            TituloGuia(when(numero){1->"Centra tu rostro";2->"Mantén los ojos abiertos";else->"Cierra los ojos"})
                            val avance=((tiempo-PAUSA_GUIA).toFloat()/duracionMuestra(paso)).coerceIn(0f,1f)
                            MarcoFacial(fotograma,numero==1,visible,avance,(alto*.52f).coerceIn(170.dp,360.dp))
                            if(numero==1){
                                Indicacion(if(tiempo>=15000)"Mejora la luz y ajusta el soporte. Retira los lentes oscuros."
                                    else "Coloca el celular frente a ti y mira al frente con buena luz.")
                                SuperficieGuia {
                                    CircularProgressIndicator(Modifier.size(18.dp),color=menta,strokeWidth=2.dp)
                                    Text(if(visible)"Rostro detectado" else if(fotograma?.parpadeo!=null)"Ajusta tu posición" else "Buscando rostro…")
                                }
                            } else {
                                Text("${segundosRestantes(paso,tiempo)} s",fontSize=48.sp,lineHeight=52.sp,fontWeight=FontWeight.Bold,color=menta)
                                Indicacion(if(numero==2)"Mira al frente con naturalidad." else "Te avisaremos cuándo abrirlos.")
                            }
                        }else{
                            MensajeGuia(paso,alto)
                        }
                    }
                }
            }
            Column(Modifier.widthIn(max=470.dp).padding(horizontal=20.dp,vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                when(estado){
                    "Oferta"->Accion("Comenzar"){prepararRostro(true)}
                    "Listo"->Accion(if(manual)"Volver a ajustes" else if(simulacion)"Iniciar simulación" else "Iniciar viaje"){iniciar()}
                    "Repetir"->Accion("Reintentar"){prepararRostro(true)}
                    "Error"->Accion("Reintentar"){prepararRostro(calibrando)}
                }
                if(estado!="Listo"){
                    val omitir=estado=="Oferta" || estado=="Repetir"
                    TextButton({if(omitir) omitirCalibracion() else salir()},Modifier.fillMaxWidth()){
                        Text(if(omitir)"Ahora no" else "Cancelar",color=Color.White,style=MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable private fun TituloGuia(texto:String){
    Text(texto,style=MaterialTheme.typography.headlineMedium,textAlign=TextAlign.Center,
        modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})
}
@Composable private fun Indicacion(texto:String){
    Text(texto,textAlign=TextAlign.Center,fontSize=17.sp,lineHeight=23.sp,color=Color(0xffe2ebf7))
}
@Composable private fun SuperficieGuia(contenido:@Composable RowScope.()->Unit){
    Surface(color=pizarra,contentColor=Color.White,shape=RoundedCornerShape(16.dp)){
        Row(Modifier.padding(16.dp,10.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),
            verticalAlignment=Alignment.CenterVertically,content=contenido)
    }
}

@Composable private fun MarcoFacial(f:Fotograma?,posicionando:Boolean,visible:Boolean,avance:Float,alto:Dp){
    val progreso by animateFloatAsState(avance,tween(190,easing=LinearEasing),label="Progreso ocular")
    Box(Modifier.heightIn(max=alto).aspectRatio(.8f,matchHeightConstraintsFirst=true),contentAlignment=Alignment.Center){
        val ovalo=RoundedCornerShape(50)
        Box(Modifier.fillMaxSize().padding(6.dp).clip(ovalo).background(pizarra)){
            if(f!=null) Image(f.imagen.asImageBitmap(),"Cámara frontal",Modifier.fillMaxSize().scale(-1f,1f),contentScale=ContentScale.Crop)
        }
        Canvas(Modifier.fillMaxSize().padding(4.dp)){
            val grosor=if(posicionando) 2.dp.toPx() else 7.dp.toPx()
            drawOval(if(posicionando && visible) menta else Color(0xff69788e),style=Stroke(grosor))
            if(!posicionando) drawArc(menta,-90f,360f*progreso,false,style=Stroke(grosor,cap=StrokeCap.Round))
            else for(x in listOf(0f,size.width)) for(y in listOf(0f,size.height)){
                val dx=if(x==0f)1 else -1
                val dy=if(y==0f)1 else -1
                val p=Offset(x+dx*10.dp.toPx(),y+dy*20.dp.toPx())
                drawLine(menta,p,p+Offset(dx*22.dp.toPx(),0f),4.dp.toPx(),StrokeCap.Round)
                drawLine(menta,p,p+Offset(0f,dy*22.dp.toPx()),4.dp.toPx(),StrokeCap.Round)
            }
        }
    }
}

@Composable private fun MensajeGuia(paso:String,alto:Dp){
    val oferta=paso=="Oferta"
    val exito=paso=="Listo"
    val color=if(exito || oferta) menta else ambar
    Box(Modifier.size((alto*.48f).coerceIn(130.dp,290.dp)),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val r=size.minDimension/2
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha=.32f),Color.Transparent),radius=r))
            for(i in 3..5) drawCircle(color.copy(alpha=.18f),r*i/5,style=Stroke(1.dp.toPx()))
            val trazo=Stroke(6.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round)
            fun punto(x:Float,y:Float)=center+Offset(r*x,r*y)
            if(exito){
                drawCircle(color.copy(alpha=.28f),r*.55f)
                drawCircle(menta,r*.55f,style=Stroke(2.dp.toPx()))
                drawPath(Path().apply{
                    moveTo(center.x-.26f*r,center.y);relativeLineTo(.18f*r,.18f*r);relativeLineTo(.36f*r,-.38f*r)
                },Color.White,style=trazo)
            }else if(!oferta){
                drawPath(Path().apply{
                    moveTo(center.x,center.y-.46f*r);relativeLineTo(.47f*r,.82f*r);relativeLineTo(-.94f*r,0f);close()
                },ambar,style=trazo)
                drawLine(ambar,punto(0f,-.11f),punto(0f,.06f),5.dp.toPx(),StrokeCap.Round)
                drawCircle(ambar,3.dp.toPx(),punto(0f,.2f))
            }
        }
        if(oferta) Simbolo(Icono.Ojo,menta,(alto*.19f).coerceIn(64.dp,115.dp))
    }
    TituloGuia(when(paso){"Oferta"->"Calibra tus ojos";"Listo"->"¡Todo listo!";"Error"->"Cámara no disponible";else->"Calibración incompleta"})
    Indicacion(when(paso){
        "Oferta"->"Toma unos 10 segundos."
        "Listo"->"Guardamos tu calibración."
        "Error"->"Comprueba el permiso de cámara y vuelve a intentarlo."
        else->"Busca más luz y centra tu rostro. Repite la prueba siguiendo la voz."
    })
    if(oferta) SuperficieGuia{
        Simbolo(Icono.Carretera,menta)
        Text("Hazlo con el vehículo estacionado.",style=MaterialTheme.typography.bodyLarge)
    }
}

@Preview(widthDp=360,heightDp=520)
@Composable private fun VistaCalibracion(){
    TemaVigia(true){
        Surface(color=noche,contentColor=Color.White){
            Column(Modifier.padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.spacedBy(16.dp)){MensajeGuia("Oferta",500.dp)}
        }
    }
}
