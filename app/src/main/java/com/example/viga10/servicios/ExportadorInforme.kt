package com.example.viga10.servicios

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.viga10.fecha
import com.example.viga10.km
import com.example.viga10.reloj
import com.example.viga10.model.ResumenViaje
import java.io.File

internal fun generarInforme(cacheDir:File,resumen:ResumenViaje):File {
    val t=resumen.viaje
    val encabezado=resumen.titulo+" · "+reloj(t.transcurrido)
    val consejo=resumen.consejo
    val informacion=listOfNotNull(t.nombre)+listOf(fecha(t.inicio)+" · "+km(t),"Cobertura ocular   ${resumen.cobertura} %","Velocidad media   ${resumen.promedio}")+
        resumen.extremos+resumen.estadisticas.map{it.first+"   "+it.second}+
        listOfNotNull(t.origen.takeIf{it.isNotBlank()}?.let{"Origen previsto   $it"},t.destino.takeIf{it.isNotBlank()}?.let{"Destino previsto   $it"})
    val detalles=resumen.eventos.map{e->
        val a=e.alerta
        listOfNotNull(e.hora,e.titulo,e.dato,a?.velocidad?.let{"%.0f km/h".format(it)},
            if(a?.latitud!=null && a.longitud!=null)"%.5f, %.5f".format(a.latitud,a.longitud) else null,
            a?.evaluacion?.let{"¿Correcta? $it"}).joinToString("   ")
    }
    val archivo=File(File(cacheDir,"reports").apply{mkdirs()},"Vigia-${t.inicio}.pdf")
    val documento=PdfDocument()
    try {
        val pincel=Paint(Paint.ANTI_ALIAS_FLAG)
        (listOf(encabezado,consejo)+informacion+detalles).flatMap{it.chunked(64)}.chunked(29).forEachIndexed{i,lineas->
            val hoja=documento.startPage(PdfDocument.PageInfo.Builder(595,842,i+1).create())
            pincel.color=0xff006858.toInt()
            pincel.textSize=23f
            hoja.canvas.drawText(if(t.simulacion)"VIGÍA   /   DEMOSTRACIÓN" else "VIGÍA   /   INFORME",35f,58f,pincel)
            pincel.textSize=13f
            pincel.color=0xff142532.toInt()
            lineas.forEachIndexed{j,linea->hoja.canvas.drawText(linea,35f,105f+j*24f,pincel)}
            documento.finishPage(hoja)
        }
        archivo.outputStream().use{documento.writeTo(it)}
    } finally { documento.close() }
    return archivo
}
