package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.datastore.preferences.core.Preferences
import com.example.viga10.interfaz.tema.TemaVigia

private fun intervaloTexto(minutos:Int)=when(minutos){
    30->"30 minutos"
    60->"1 hora"
    else->"${minutos/60} horas"
}

@Composable private fun Seccion(titulo:String,contenido:@Composable ColumnScope.()->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text(titulo,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
        Surface(color=MaterialTheme.colorScheme.surfaceContainer,shape=MaterialTheme.shapes.large){
            Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),content=contenido)
        }
    }
}

@Composable private fun FilaAjuste(titulo:String,valor:String="",activo:Boolean=true,accion:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(enabled=activo,onClick=accion).heightIn(min=54.dp).padding(vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Column(Modifier.weight(1f)){
            Text(titulo,color=MaterialTheme.colorScheme.onSurface.copy(alpha=if(activo)1f else .48f))
            if(valor.isNotEmpty())Text(valor,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if(activo) Text("›",fontSize=26.sp,color=MaterialTheme.colorScheme.primary)
    }
}

@Composable private fun Sesion.Interruptor(titulo:String,clave:Preferences.Key<Boolean>,inicial:Boolean=true){
    val marcado=preferencias[clave]?:inicial
    Row(Modifier.fillMaxWidth().toggleable(marcado,role=Role.Switch){
        if(clave==claveSonido || clave==claveVibracion) detenerPrueba()
        guardarPreferencia(clave,it)
    }.heightIn(min=54.dp),verticalAlignment=Alignment.CenterVertically){
        Text(titulo,Modifier.weight(1f))
        Switch(marcado,null)
    }
}

@Composable private fun Nota(texto:String){
    Text(texto,Modifier.padding(bottom=9.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable private fun SelectorSensibilidad(actual:Int,cambiar:(Int)->Unit){
    val etiquetas=listOf("Baja","Media","Alta")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()){
        etiquetas.forEachIndexed{i,titulo->
            SegmentedButton(selected=i==actual,onClick={cambiar(i)},
                shape=SegmentedButtonDefaults.itemShape(i,etiquetas.size),icon={}){
                Text(titulo)
            }
        }
    }
}

@Composable fun ActividadPrincipal.PantallaAjustes(area:Modifier){
    var ventana by rememberSaveable{mutableStateOf("")}
    val personalizado=preferencias[perfil]!=null
    val audible=preferencias[claveSonido]!=false
    val minutos=(preferencias.intervaloMs()/60000).toInt()
    val tema=(preferencias[claveTema]?:0).coerceIn(temas.indices)
    DisposableEffect(Unit){onDispose{detenerPrueba()}}
    LazyColumn(area,contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        item("titulo"){Text("Ajustes",style=MaterialTheme.typography.headlineMedium)}
        item("perfil"){
            Surface(color=azulMarino,contentColor=androidx.compose.ui.graphics.Color.White,shape=MaterialTheme.shapes.large){
                Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Simbolo(Icono.Ojo,menta,30.dp)
                        Text("Calibración ocular",style=MaterialTheme.typography.titleLarge)
                    }
                    Text(if(personalizado)"Perfil personalizado activo" else "Valores predeterminados",color=menta)
                    preferencias[fechaPerfil]?.let{Text("Última calibración · "+fecha(it),style=MaterialTheme.typography.bodySmall)}
                    Accion(if(personalizado)"Recalibrar ojos" else "Calibrar ahora"){solicitar("cal")}
                    if(personalizado) TextButton({ventana="Borrar calibración"}){Text("Borrar calibración",color=menta)}
                }
            }
        }
        item("deteccion"){
            Seccion("Detección"){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Sensibilidad",Modifier.weight(1f))
                    TextButton({ventana="Sensibilidad"}){Text("¿Cómo funciona?")}
                }
                SelectorSensibilidad(preferencias[sensibilidad]?:1){guardarPreferencia(sensibilidad,it)}
                Spacer(Modifier.height(8.dp))
                Interruptor("Mantener cámara visible",mantenerCamara,false)
                Nota(if(preferencias[mantenerCamara]==true)"La vista previa permanecerá visible al conducir." else "La vista previa se oculta a los 5 segundos. La detección continúa.")
            }
        }
        item("alertas"){
            Seccion("Alertas"){
                Interruptor("Sonido",claveSonido)
                Interruptor("Vibración",claveVibracion)
                if(!audible && preferencias[claveVibracion]==false)
                    Text("Solo verás la alerta en pantalla. Activa el sonido o la vibración.",color=MaterialTheme.colorScheme.error)
                HorizontalDivider()
                FilaAjuste("Tipo de alarma",sonidos[preferencias.sonido()],audible){ventana="Tipo de alarma"}
                if(audible){
                    var volumen by remember(preferencias.volumen()){mutableFloatStateOf(preferencias.volumen().toFloat())}
                    Text("Volumen de Vigía · ${volumen.toInt()} %",style=MaterialTheme.typography.labelLarge)
                    Slider(volumen,{volumen=it},valueRange=10f..100f,steps=8,
                        onValueChangeFinished={detenerPrueba();guardarPreferencia(volumenAlarma,volumen.toInt())})
                    Nota("El volumen de alarmas del teléfono fija el máximo.")
                }
                OutlinedButton({probar()},Modifier.fillMaxWidth(),enabled=audible || preferencias[claveVibracion]!=false){Text("Probar alarma")}
            }
        }
        item("viaje"){
            Seccion("Viaje"){
                Interruptor("Registrar recorrido GPS",claveGps)
                Interruptor("Recordar descansos",descanso)
                FilaAjuste("Intervalo de descanso",intervaloTexto(minutos),preferencias[descanso]!=false){ventana="Intervalo de descanso"}
            }
        }
        item("tema"){Seccion("Apariencia"){FilaAjuste("Tema",temas[tema]){ventana="Tema"}}}
        item("herramientas"){
            Seccion("Herramientas"){
                FilaAjuste("Prueba de detección"){solicitar("diagnostico")}
                Interruptor("Simulación ×120",modoSimulado,false)
                Nota(if(simulacion)"Simulación activa. Desactívala antes de un viaje real." else "Simula el recorrido y acelera el reloj. La cámara funciona en tiempo real.")
                FilaAjuste("Restablecer ajustes"){ventana="Restablecer ajustes"}
            }
        }
        item("informacion"){
            Seccion("Información"){
                listOf("Privacidad","Cómo funciona","Acerca de Vigía").forEach{nombre->FilaAjuste(nombre){ventana=nombre}}
            }
        }
        item("version"){Text("Vigía 1.0",style=MaterialTheme.typography.labelMedium)}
    }
    if(ventana.isEmpty()) return
    val opciones=when(ventana){
        "Tipo de alarma"->sonidos
        "Tema"->temas
        "Intervalo de descanso"->intervalos.map(::intervaloTexto)
        else->emptyList()
    }
    val borrar=ventana=="Borrar calibración"
    val confirmar=borrar || ventana=="Restablecer ajustes"
    var seleccion by rememberSaveable(ventana){mutableIntStateOf(when(ventana){
        "Tipo de alarma"->preferencias.sonido()
        "Tema"->tema
        else->intervalos.indexOf(minutos)
    })}
    fun cerrar(){detenerPrueba();ventana=""}
    AlertDialog(onDismissRequest={cerrar()},title={Text(ventana)},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            if(opciones.isNotEmpty()){
                opciones.forEachIndexed{i,opcion->
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Row(Modifier.weight(1f).selectable(seleccion==i,role=Role.RadioButton){seleccion=i}
                            .heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically){
                            RadioButton(seleccion==i,null)
                            Spacer(Modifier.width(10.dp))
                            Text(opcion)
                        }
                        if(ventana=="Tipo de alarma") IconButton({probar(i)},Modifier.semantics{contentDescription="Escuchar $opcion"}){
                            Simbolo(Icono.Reproducir,MaterialTheme.colorScheme.primary,20.dp)
                        }
                    }
                }
            }else Text(when(ventana){
                "Sensibilidad"->"Baja · Requiere un cierre más marcado.\n\nMedia · Usa el umbral de tu perfil o el predeterminado.\n\nAlta · Detecta cierres menos marcados y puede generar más falsas alarmas.\n\nEl tiempo de activación sigue siendo de 1,5 segundos."
                "Privacidad"->"El análisis facial ocurre en tu celular. Vigía no guarda fotos ni videos.\n\nLos viajes y evaluaciones se guardan localmente. El GPS es opcional. Al cargar mapas se solicitan zonas del mapa a servicios externos. Las búsquedas de direcciones pueden enviarse al servicio de ubicación del teléfono. Puedes borrar los lugares recientes en el buscador. Los PDF compartidos pueden incluir coordenadas."
                "Cómo funciona"->"1. Estaciona y fija el celular frente a ti.\n\n2. Calibra tus ojos si lo deseas.\n\n3. Inicia el viaje y espera la confirmación.\n\n4. Al estacionar, mantén presionado Finalizar durante 2 segundos y revisa el informe."
                "Borrar calibración"->"Se volverán a usar los umbrales predeterminados. Tus viajes y demás ajustes se conservarán."
                "Restablecer ajustes"->"Se recuperarán los valores iniciales, incluido el registro GPS, y se desactivará la simulación. Conservarás tus viajes y tu calibración."
                else->"Vigía 1.0 · Proyecto académico 2026\n\nCristian Cabrera Layme\nUniversidad Nacional de Moquegua\nIngeniería de Sistemas e Informática\n\nAsistente experimental de detección ocular. Puede fallar con poca luz o lentes oscuros. No garantiza una conducción segura."
            })
        }
    },confirmButton={
        TextButton({
            when(ventana){
                "Tipo de alarma"->guardarPreferencia(tipoSonido,seleccion)
                "Tema"->guardarPreferencia(claveTema,seleccion)
                "Intervalo de descanso"->guardarPreferencia(minutosDescanso,intervalos[seleccion])
                "Borrar calibración","Restablecer ajustes"->restablecer(borrar)
            }
            cerrar()
            if(confirmar || opciones.isNotEmpty())android.widget.Toast.makeText(this,"Cambios aplicados",0).show()
        }){Text(when{borrar->"Borrar";confirmar->"Restablecer";opciones.isNotEmpty()->"Guardar";else->"Entendido"})}
    },dismissButton={if(confirmar || opciones.isNotEmpty())TextButton({cerrar()}){Text("Cancelar")}})
}

@Preview(widthDp=340)
@Composable private fun VistaSensibilidad(){TemaVigia(false){SelectorSensibilidad(1){}}}
