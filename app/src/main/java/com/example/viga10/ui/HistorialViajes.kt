package com.example.viga10.ui

import com.example.viga10.*
import com.example.viga10.data.*
import com.example.viga10.model.*
import com.example.viga10.servicios.*

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal enum class FiltroViaje(val texto:String){
    TODOS("Todos"), ALARMAS("Con alarmas"), SIMULACION("Simulaciones")
}

internal fun RegistroViaje.coincide(filtro:FiltroViaje)=when(filtro){
    FiltroViaje.TODOS->true
    FiltroViaje.ALARMAS->alarmas>0 && !viaje.simulacion
    FiltroViaje.SIMULACION->viaje.simulacion
}

private fun diaCalendario(ms:Long)=Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
private fun Viaje.fechaLocal()=Instant.ofEpochMilli(inicio).atZone(ZoneId.systemDefault())
internal fun Viaje.tituloHistorial()=nombre?.takeIf{it.isNotBlank()} ?: when{
    simulacion->"Viaje de demostración"
    destino.isNotBlank()->listOf(origen,destino).filter{it.isNotBlank()}.joinToString(" → ")
    else->"Viaje de las "+fechaLocal().format(DateTimeFormatter.ofPattern("HH:mm"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ActividadPrincipal.ListaViajes(area:Modifier,lista:LazyListState){
    var intento by rememberSaveable {mutableIntStateOf(0)}
    var fallo by remember {mutableStateOf(false)}
    val registros by remember(intento){repositorio.registros().catch{fallo=true}}.collectAsState(initial=null)
    val todos=registros.orEmpty()
    var filtro by rememberSaveable{mutableStateOf(FiltroViaje.TODOS)}
    var desde by rememberSaveable{mutableStateOf<Long?>(null)}
    var hasta by rememberSaveable{mutableStateOf<Long?>(null)}
    var calendario by rememberSaveable{mutableStateOf(false)}
    var editar by rememberSaveable{mutableStateOf<String?>(null)}
    var eliminar by rememberSaveable{mutableStateOf<String?>(null)}
    val alcance=rememberCoroutineScope()
    val formato=DateTimeFormatter.ofPattern("d MMM yyyy",Locale.forLanguageTag("es-PE"))
    val hoy=LocalDate.now()
    val periodo=remember(todos,desde,hasta){
        val inicio=desde?.let(::diaCalendario)
        val fin=hasta?.let(::diaCalendario)
        todos.filter{
            val dia=it.viaje.fechaLocal().toLocalDate()
            (inicio==null || dia>=inicio) && (fin==null || dia<=fin)
        }
    }
    val reales=remember(periodo){periodo.filterNot{it.viaje.simulacion}}
    val grupos=remember(periodo,filtro){periodo.filter{it.coincide(filtro)}.groupBy{it.viaje.fechaLocal().toLocalDate()}}
    fun arriba(){alcance.launch{lista.scrollToItem(0)}}
    LazyColumn(area,state=lista,contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item("cabecera"){
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("Historial",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium)
                TextButton({calendario=true}){Text("Fechas")}
            }
            if(desde!=null) TextButton({desde=null;hasta=null;arriba()}){
                Text(diaCalendario(desde!!).format(formato)+" – "+diaCalendario(hasta?:desde!!).format(formato)+"   ×")
            }
        }
        when{
            fallo->item{Panel{Text("No se pudo cargar el historial.");TextButton({fallo=false;intento++}){Text("Reintentar")}}}
            registros==null->item{LinearProgressIndicator(Modifier.fillMaxWidth())}
            todos.isEmpty()->item{Panel{
                Text("Aún no tienes viajes",style=MaterialTheme.typography.titleMedium)
                Text("Al finalizar tu primer viaje podrás ponerle nombre y revisar el informe.")
            }}
            else->{
                item("resumen"){
                    Surface(color=azulMarino,contentColor=Color.White,shape=MaterialTheme.shapes.large){
                        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Text(if(desde==null)"Actividad real acumulada" else "Actividad real del período",color=menta,style=MaterialTheme.typography.labelLarge)
                            Row{
                                val distancia=if(reales.any{it.conGps}) "%.1f".format(reales.sumOf{it.viaje.metros}/1000) else "—"
                                listOf("Viajes" to reales.size.toString(),"Km con GPS" to distancia,"Alarmas" to reales.sumOf{it.alarmas}.toString()).forEach{(nombre,valor)->
                                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                                        Text(valor,style=MaterialTheme.typography.titleLarge)
                                        Text(nombre,style=MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
                item("filtros"){
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        items(FiltroViaje.entries,key={it.name}){opcion->
                            FilterChip(filtro==opcion,{filtro=opcion;arriba()},{Text(opcion.texto)})
                        }
                    }
                }
                if(grupos.isEmpty())item{Panel{
                    Text("No hay viajes con estos filtros.")
                    TextButton({filtro=FiltroViaje.TODOS;desde=null;hasta=null;arriba()}){Text("Mostrar todos")}
                }}
                grupos.forEach{(dia,registrosDia)->
                    item("fecha-$dia"){
                        Text(when(dia){hoy->"Hoy";hoy.minusDays(1)->"Ayer";else->dia.format(formato)},
                            style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
                    }
                    items(registrosDia,key={it.viaje.id}){registro->
                        val t=registro.viaje
                        TarjetaHistorial(registro,{seleccionado=t;pantalla="Informe"},{editar=t.id},{eliminar=t.id})
                    }
                }
            }
        }
    }
    if(calendario){
        val rango=rememberDateRangePickerState(initialSelectedStartDateMillis=desde,initialSelectedEndDateMillis=hasta)
        DatePickerDialog(onDismissRequest={calendario=false},confirmButton={
            TextButton({
                desde=rango.selectedStartDateMillis
                hasta=rango.selectedEndDateMillis?:desde
                calendario=false
                arriba()
            },enabled=rango.selectedStartDateMillis!=null){Text("Aplicar")}
        },dismissButton={TextButton({calendario=false}){Text("Cancelar")}}){
            DateRangePicker(rango,modifier=Modifier.heightIn(max=480.dp),title=null,headline=null,showModeToggle=false)
        }
    }
    val t=todos.find{it.viaje.id==(editar?:eliminar)}?.viaje?:return
    val borrando=eliminar!=null
    var texto by rememberSaveable(t.id){mutableStateOf(t.nombre.orEmpty())}
    var error by remember{mutableStateOf(false)}
    var guardando by remember{mutableStateOf(false)}
    fun cerrar(){editar=null;eliminar=null}
    AlertDialog(onDismissRequest={if(!guardando)cerrar()},title={Text(if(borrando)"¿Eliminar este viaje?" else "Nombre del viaje")},
        text={Column{
            if(borrando)Text("Se eliminarán «${t.tituloHistorial()}», su recorrido y sus alertas.")
            else OutlinedTextField(texto,{if(it.length<=48)texto=it},singleLine=true,
                placeholder={Text("Turno de mañana")},supportingText={Text("Opcional · ${texto.length}/48. Déjalo vacío para quitarlo.")})
            if(error)Text("No se pudo guardar el cambio.",color=MaterialTheme.colorScheme.error)
        }},confirmButton={
            TextButton({guardando=true;alcance.launch{
                try{
                    if(borrando)repositorio.borrar(t) else repositorio.renombrar(t.id,texto)
                    cerrar()
                }catch(e:Exception){error=true;guardando=false}
            }},enabled=!guardando){Text(if(borrando)"Eliminar" else "Guardar")}
        },dismissButton={TextButton({cerrar()},enabled=!guardando){Text("Cancelar")}})
}

@Composable private fun TarjetaHistorial(registro:RegistroViaje,abrir:()->Unit,nombrar:()->Unit,borrar:()->Unit){
    val t=registro.viaje
    val n=registro.alarmas
    val hora=t.fechaLocal().format(DateTimeFormatter.ofPattern("HH:mm"))
    var menu by remember{mutableStateOf(false)}
    val color=when{t.simulacion->Color(0xff479de4);t.estado!="COMPLETED"->Color.Gray;n>0->Color(0xffed6170);else->Color(0xff15ab87)}
    Surface(onClick=abrir,shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surfaceContainer){
        Row(Modifier.fillMaxWidth().padding(start=16.dp,top=14.dp,bottom=14.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(11.dp).background(color,CircleShape))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(t.tituloHistorial(),style=MaterialTheme.typography.titleMedium,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text("$hora  ·  ${reloj(t.transcurrido)}  ·  "+if(registro.conGps)km(t) else "Sin GPS",
                    style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text((if(t.simulacion)"Simulación · " else "")+(if(t.estado!="COMPLETED")"Incompleto · " else "")+
                    when(n){0->"Sin alarmas";1->"1 alarma";else->"$n alarmas"},style=MaterialTheme.typography.labelMedium)
            }
            Box{
                IconButton({menu=true},Modifier.semantics{contentDescription="Opciones del viaje"}){Text("⋮",fontSize=26.sp)}
                DropdownMenu(menu,{menu=false}){
                    DropdownMenuItem({Text(if(t.nombre==null)"Poner nombre" else "Cambiar nombre")},{menu=false;nombrar()})
                    DropdownMenuItem({Text("Eliminar",color=MaterialTheme.colorScheme.error)},{menu=false;borrar()})
                }
            }
        }
    }
}
