package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import android.os.Bundle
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

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import java.util.concurrent.Executors
import android.view.WindowManager

@Composable fun Sesion.Camara(){
    DisposableEffect(Unit){
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val ejecutor=Executors.newSingleThreadExecutor()
        val camara=CamaraOcular(applicationContext)
        val futuro=ProcessCameraProvider.getInstance(this@Camara)
        val analisis=ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        var liberado=false
        var proveedor:ProcessCameraProvider?=null
        futuro.addListener({
            if(!liberado) try {
                proveedor=futuro.get()
                analisis.setAnalyzer(ejecutor){ captura->
                    try {
                        val resultado=camara.procesar(captura,ajustes,!diagnostico || puntosVisibles)
                        mainExecutor.execute { if(!liberado && enPrimerPlano) alRecibirFotograma(resultado) }
                    } catch(e:Exception){
                        mainExecutor.execute { if(!liberado) error="No se pudo analizar la imagen. ${e.message}" }
                    } finally { captura.close() }
                }
                proveedor?.bindToLifecycle(this@Camara,CameraSelector.DEFAULT_FRONT_CAMERA,analisis)
            }catch(e:Exception){error="Cámara no disponible. ${e.message}"}
        },mainExecutor)
        onDispose {
            liberado=true
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            analisis.clearAnalyzer()
            proveedor?.unbind(analisis)
            ejecutor.execute { camara.cerrar() }
            ejecutor.shutdown()
        }
    }
}

