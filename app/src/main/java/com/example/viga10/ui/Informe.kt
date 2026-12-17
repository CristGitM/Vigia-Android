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
import kotlinx.coroutines.flow.catch
import androidx.core.content.FileProvider

@Composable fun ActividadPrincipal.Informe(idViaje:String){
    val t=seleccionado
    var intento by remember(idViaje){mutableIntStateOf(0)}
    var fallo by remember(idViaje,intento){mutableStateOf(false)}
    val datos by remember(idViaje,intento){
        modelo.informe(idViaje).catch{ fallo=true }
    }.collectAsState(initial=null)
    if(fallo){
        TextButton({intento++}){Text("Error al cargar el informe · Reintentar")}
        return
    }
    val informe=datos?:run { LinearProgressIndicator(Modifier.fillMaxWidth()); return }
    val resumen=remember(t,informe){ResumenViaje(t,informe)}
    ResumenInteractivo(resumen)
    fun exportar(compartir:Boolean){
        runCatching {
            val archivo=generarInforme(cacheDir,resumen)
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
        TextButton({modelo.eliminar(t);pantalla="Historial"}){Text("Eliminar")}
    },dismissButton={TextButton({confirmar=false}){Text("Cancelar")}})
}

