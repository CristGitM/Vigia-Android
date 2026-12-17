package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import androidx.core.content.FileProvider
import java.io.File

@Composable fun ActividadPrincipal.Informe(){
    val t=seleccionado
    val datos by remember(t.id){
        kotlinx.coroutines.flow.combine(repositorio.puntos(t.id),repositorio.alertas(t.id),repositorio.interrupciones(t.id)){p,a,i->DatosInforme(p,a,i)}
    }.collectAsState(initial=null)
    val informe=datos?:run { LinearProgressIndicator(Modifier.fillMaxWidth()); return }
    val resumen=remember(t,informe){ResumenViaje(t,informe)}
    ResumenInteractivo(resumen)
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
    fun exportar(compartir:Boolean){
        runCatching {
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
            pdf=archivo
            if(compartir){
                val uri=FileProvider.getUriForFile(this,"$packageName.files",archivo)
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Compartir informe"))
            } else descarga.launch(archivo.name)
        }.onFailure{android.widget.Toast.makeText(this,"No se pudo exportar",1).show()}
    }
    Accion("Guardar PDF"){exportar(false)}
    OutlinedButton({exportar(true)}){Text("Compartir PDF")}
    TextButton({pantalla="Inicio"}){Text("Volver al inicio")}
    var confirmar by remember{mutableStateOf(false)}
    TextButton({confirmar=true}){Text("Eliminar viaje")}
    if(confirmar) AlertDialog(onDismissRequest={confirmar=false},title={Text("¿Eliminar viaje y recorrido?")},confirmButton={
        TextButton({repositorio.eliminar(t);pantalla="Historial"}){Text("Eliminar")}
    },dismissButton={TextButton({confirmar=false}){Text("Cancelar")}})
}

