package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.util.*
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

internal fun colorEvento(e:EventoViaje)=when(e.alerta?.nivel){
    "Alarma"->Color(0xffc42443)
    "Aviso"->Color(0xffffc344)
    "Reinicio"->Color(0xff1564bf)
    else->Color(0xff58667a)
}

internal fun MapView.marcar(pos:GeoPoint,texto:String,fondo:Color,accion:(()->Unit)?=null){
    val lado=(36*resources.displayMetrics.density).toInt()
    val imagen=Bitmap.createBitmap(lado,lado,Bitmap.Config.ARGB_8888)
    val centro=lado/2f
    val pincel=Paint(Paint.ANTI_ALIAS_FLAG)
    val lienzo=Canvas(imagen)
    pincel.color=android.graphics.Color.WHITE
    lienzo.drawCircle(centro,centro,centro,pincel)
    pincel.color=fondo.toArgb()
    lienzo.drawCircle(centro,centro,centro*.87f,pincel)
    pincel.color=if(texto=="!") android.graphics.Color.BLACK else android.graphics.Color.WHITE
    pincel.typeface=Typeface.DEFAULT_BOLD
    pincel.textAlign=Paint.Align.CENTER
    pincel.textSize=lado*if(texto.length>2).31f else .43f
    lienzo.drawText(texto,centro,centro-(pincel.ascent()+pincel.descent())/2,pincel)
    overlays.add(Marker(this).apply{
        position=pos
        icon=BitmapDrawable(resources,imagen)
        setAnchor(.5f,.5f)
        setOnMarkerClickListener { _,_->accion?.invoke();true }
    })
}

@Composable fun ActividadPrincipal.MapaInforme(r:ResumenViaje,grande:Boolean,foco:String?,seleccionar:(String)->Unit){
    val mapa=remember{MapView(this).apply{setMultiTouchControls(true)
        overlayManager.tilesOverlay.setLoadingBackgroundColor(0xffedf2f5.toInt())
        overlayManager.tilesOverlay.setLoadingLineColor(0xffdae4ea.toInt())}}
    DisposableEffect(mapa){mapa.onResume();onDispose{mapa.onPause();mapa.onDetach()}}
    val conectado=hayInternet()
    LaunchedEffect(conectado){mapa.setUseDataConnection(conectado);mapa.invalidate()}
    Column{
        AndroidView(factory={mapa},modifier=Modifier.fillMaxWidth().then(if(grande) Modifier.weight(1f) else Modifier.height(205.dp)).clip(RoundedCornerShape(18.dp)))
        Text((if(conectado) "" else "Sin conexión · Trazado GPS · ")+"© OpenStreetMap",style=MaterialTheme.typography.labelSmall)
    }
    val ruta=r.datos.puntos
    LaunchedEffect(ruta,r.ubicados.map{it.id},foco){
        val puntos=ruta.map{GeoPoint(it.latitud,it.longitud)}
        val destinos=r.ubicados.associate{e->e.id to GeoPoint(e.alerta!!.latitud!!,e.alerta.longitud!!)}
        mapa.overlays.clear()
        if(puntos.isNotEmpty()){
            tramosGps(ruta).forEach { tramo ->
                if(tramo.count()>1) mapa.overlays.add(Polyline(mapa).apply{
                    setPoints(puntos.slice(tramo))
                    outlinePaint.color=0xff008f88.toInt()
                    outlinePaint.strokeWidth=10f
                }) else mapa.marcar(puntos[tramo.first],"·",Color(0xff007856))
            }
            if(r.origenGps!=null && r.destinoGps!=null && puntos.first()==puntos.last()){
                mapa.marcar(puntos.first(),"O/D",azulMarino)
            }else{
                if(r.origenGps!=null) mapa.marcar(puntos.first(),"O",Color(0xff007856))
                if(r.destinoGps!=null) mapa.marcar(puntos.last(),"D",azulMarino)
            }
        }
        r.ubicados.sortedBy{if(it.id==foco)2 else if(it.numero!=null)1 else 0}.forEach{e->
            val texto=e.numero?.toString()?:when(e.alerta?.nivel){"Aviso"->"!";"Reinicio"->"R";else->"D"}
            mapa.marcar(destinos.getValue(e.id),texto,colorEvento(e)){seleccionar(e.id)}
        }
        val todos=puntos+destinos.values
        mapa.post{
            val centro=foco?.let{destinos[it]}
            if(centro!=null || todos.distinct().size==1){
                mapa.controller.setZoom(17.0)
                mapa.controller.setCenter(centro?:todos.first())
            }else if(todos.isNotEmpty()) mapa.zoomToBoundingBox(BoundingBox.fromGeoPoints(todos),false,(44*resources.displayMetrics.density).toInt())
            mapa.invalidate()
        }
    }
}
