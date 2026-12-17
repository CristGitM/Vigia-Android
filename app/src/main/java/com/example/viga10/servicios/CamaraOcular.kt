package com.example.viga10.servicios

import com.example.viga10.model.*

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.core.RunningMode
import kotlin.math.hypot

data class Fotograma(val imagen: Bitmap, val parpadeo: Ojos?, val indiceOcular: Ojos?,
                 val lectura: Lectura, val fotogramasPorSegundo: Int, val configuracion: Ajustes, val centrado:Boolean)

class CamaraOcular(private val contexto: Context) {
    private var detector: FaceLandmarker? = null
    private var anterior = -1L
    private var desde = SystemClock.elapsedRealtime()
    private var cantidad = 0
    private var fotogramasPorSegundo = 0

    private fun crearDetector() = FaceLandmarker.createFromOptions(contexto,
        FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("face_landmarker.task").build())
            .setRunningMode(RunningMode.VIDEO)
            .setOutputFaceBlendshapes(true).build())

    fun procesar(entradaCamara: ImageProxy, configuracion: Ajustes, mostrarPuntos:Boolean): Fotograma {
        val modelo = detector ?: crearDetector().also { detector = it }
        val ahora = maxOf(anterior + 1, SystemClock.elapsedRealtime())
        anterior = ahora
        val original = entradaCamara.toBitmap()
        val vertical = Bitmap.createBitmap(original, 0, 0, original.width, original.height,
            Matrix().apply { postRotate(entradaCamara.imageInfo.rotationDegrees.toFloat()) }, true)
        val vista = vertical.copy(Bitmap.Config.ARGB_8888, true)
        val entrada = BitmapImageBuilder(vertical).build()
        val resultado = try { modelo.detectForVideo(entrada, ahora) } finally { entrada.close() }
        val puntos = resultado.faceLandmarks().firstOrNull()
        val puntuaciones = resultado.faceBlendshapes().orElse(emptyList()).firstOrNull()
            ?.associate { it.categoryName() to it.score() }.orEmpty()
        val izquierdo = puntuaciones["eyeBlinkLeft"]
        val derecho = puntuaciones["eyeBlinkRight"]
        val parpadeo = if (izquierdo != null && derecho != null && puntos != null) Ojos(izquierdo, derecho) else null
        val lienzo = Canvas(vista)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.CYAN }
        val indiceOcular = puntos?.let { referencias ->
            fun x(i: Int) = referencias[i].x() * vista.width
            fun y(i: Int) = referencias[i].y() * vista.height
            fun distancia(i: Int, j: Int) = hypot(x(i) - x(j), y(i) - y(j))
            fun proporcion(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int): Float {
                if(mostrarPuntos) for (i in intArrayOf(a,b,c,d,e,f)) lienzo.drawCircle(x(i), y(i), 2f, pincel)
                return (distancia(b,f) + distancia(c,e)) / (2 * distancia(a,d))
            }
            Ojos(proporcion(362,385,387,263,373,380), proporcion(33,160,158,133,153,144))
                .takeIf { it.izquierdo.isFinite() && it.derecho.isFinite() }
        }
        cantidad++
        if (ahora - desde >= 1000) {
            fotogramasPorSegundo = (1000L * cantidad / (ahora - desde)).toInt()
            desde = ahora
            cantidad = 0
        }
        val nariz = puntos?.getOrNull(1)
        val centrado = nariz != null && nariz.x() in .32f.. .68f && nariz.y() in .28f.. .72f
        return Fotograma(vista, parpadeo, indiceOcular, Lectura(), fotogramasPorSegundo, configuracion, centrado)
    }

    fun cerrar() = detector?.close()
}
