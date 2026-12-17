package com.example.viga10.navegacion

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import com.example.viga10.*
import com.example.viga10.ui.*

internal fun rutaVigia(pantalla:String,id:String)=when(pantalla){
    "Informe" -> "Informe/$id"
    "Cámara" -> "Camara"
    else -> pantalla
}

@Composable
internal fun ActividadPrincipal.NavegacionVigia(area:Modifier){
    val nav=rememberNavController()
    val inicio=rememberLazyListState()
    val historial=rememberLazyListState()
    val estados=rememberSaveableStateHolder()
    val contenido=Modifier.fillMaxSize()
    val ruta=rutaVigia(pantalla,seleccionado.id)
    // Volver se resuelve en la actividad para proteger el viaje en curso.
    LaunchedEffect(ruta){
        nav.navigate(ruta){
            popUpTo("Inicio")
            launchSingleTop=true
        }
    }
    NavHost(navController=nav,startDestination="Inicio",modifier=area,
        enterTransition={EnterTransition.None},exitTransition={ExitTransition.None}){
        composable("Inicio"){ Inicio(contenido,inicio) }
        composable("Historial"){
            estados.SaveableStateProvider("historial"){ ListaViajes(contenido,historial) }
        }
        composable("Ajustes"){
            estados.SaveableStateProvider("ajustes"){ PantallaAjustes(contenido) }
        }
        composable("Ruta"){ SelectorRuta(contenido) }
        composable("Camara"){
            if(pantalla=="Cámara"){
                if(enPrimerPlano && error.isEmpty() && etapa!="Oferta") Camara()
                val activo=viaje
                when {
                    activo!=null -> PanelViaje(contenido,activo)
                    diagnostico -> PruebaDeteccionOcular(contenido)
                    else -> AsistenteCalibracion(contenido)
                }
            }
        }
        composable("Finalizando"){
            Column(contenido,verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                CircularProgressIndicator()
                Text("Guardando destino GPS…",Modifier.padding(16.dp))
            }
        }
        composable("Informe/{idViaje}"){entrada->
            val id=entrada.arguments?.getString("idViaje")
            if(id!=null && id==seleccionado.id){
                Column(contenido.verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement=Arrangement.spacedBy(15.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        TextButton({pantalla="Historial"}){Text("← Atrás")}
                        Text("Informe",style=MaterialTheme.typography.headlineMedium)
                    }
                    Informe(id)
                }
            }
        }
        composable("Permiso"){
            Column(contenido.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(15.dp)){
                Text("Permiso",style=MaterialTheme.typography.headlineMedium)
                Text("Activa la cámara para analizar los ojos. La ubicación es opcional.")
                Accion("Abrir permisos"){
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))
                }
                TextButton({pantalla="Inicio"}){Text("Volver")}
            }
        }
    }
}
