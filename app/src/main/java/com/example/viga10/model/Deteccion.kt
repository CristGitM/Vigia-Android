package com.example.viga10.model


data class Ojos(val izquierdo:Float,val derecho:Float)
data class Ajustes(val usarGeometria:Boolean=false,val l:Float=.7f,val r:Float=.7f,val espera:Long=1500)
data class Lectura(val cerrado:Boolean=false,val duracion:Long=0,val alarma:Boolean=false,
    val parpadeo:Boolean=false,val msValidos:Long=0,val msCerrados:Long=0)

fun calibrar(abiertos:List<Pair<Ojos,Ojos>>,cerrados:List<Pair<Ojos,Ojos>>):List<Float>? {
    if(minOf(abiertos.size,cerrados.size)<6) return null
    fun umbrales(obtener:(Pair<Ojos,Ojos>)->Float, inverso:Boolean):Float? {
        val a=abiertos.map(obtener).sorted()[abiertos.size/2]
        val b=cerrados.map(obtener).sorted()[cerrados.size/2]
        if(if(inverso) a-b<.045f else b-a<.25f) return null
        return a+.6f*(b-a)
    }
    return listOf(umbrales({it.first.izquierdo},false)?:return null,
        umbrales({it.first.derecho},false)?:return null,
        umbrales({it.second.izquierdo},true)?:return null,
        umbrales({it.second.derecho},true)?:return null)
}

class AnalizadorSomnolencia {
    private var anterior:Long?=null
    private var inicio:Long?=null
    private var reapertura:Long?=null
    private var alarma=false
    fun reiniciar():Lectura {
        anterior=null
        inicio=null
        reapertura=null
        alarma=false
        return Lectura()
    }

    fun actualizar(ahora:Long,ojos:Ojos?,s:Ajustes):Lectura {
        val delta=ahora-(anterior?:ahora)
        if(ojos==null || delta !in 0..500) {
            anterior=null
            inicio=null
            reapertura=null
        }
        if(ojos==null) return Lectura(alarma=alarma)
        val transcurrido=if(anterior==null) 0L else delta
        anterior=ahora
        fun cerrado(v:Float,t:Float)=if(s.usarGeometria) v<=t else v>=t
        val l=cerrado(ojos.izquierdo,s.l)
        val r=cerrado(ojos.derecho,s.r)
        val previo=inicio
        if(l && r) {
            reapertura=null
            inicio=previo?:ahora
            val duracion=ahora-(previo?:ahora)
            if(duracion>=s.espera) alarma=true
            return Lectura(true,duracion,alarma,false,transcurrido,if(previo!=null) transcurrido else 0)
        }
        inicio=null
        reapertura=if(!l && !r) reapertura?:ahora else null
        if(ahora-(reapertura?:ahora)>=2000) alarma=false
        return Lectura(alarma=alarma,parpadeo=previo!=null && ahora-previo in 60..500,msValidos=transcurrido)
    }
}


data class ConteoPrueba(val parpadeos:Int=0,val alarmas:Int=0){
    fun registrar(previa:Lectura,actual:Lectura)=when {
        actual.alarma && !previa.alarma -> copy(alarmas=alarmas+1)
        actual.parpadeo -> copy(parpadeos=parpadeos+1)
        else -> this
    }
}

enum class Gesto(val mensaje:String){
    AUSENTE("Rostro no detectado"), ABIERTOS("Ojos abiertos"),
    IZQUIERDO("Ojo izquierdo cerrado"), DERECHO("Ojo derecho cerrado"),
    AMBOS("Ojos cerrados"), ALARMA("Alarma activada")
}

fun gestoActual(ojos:Ojos?,ajustes:Ajustes,alarma:Boolean):Gesto {
    if(ojos==null) return Gesto.AUSENTE
    if(alarma) return Gesto.ALARMA
    fun cerrado(valor:Float,umbral:Float)=if(ajustes.usarGeometria) valor<=umbral else valor>=umbral
    val izq=cerrado(ojos.izquierdo,ajustes.l)
    val der=cerrado(ojos.derecho,ajustes.r)
    return when {
        izq && der -> Gesto.AMBOS
        izq -> Gesto.IZQUIERDO
        der -> Gesto.DERECHO
        else -> Gesto.ABIERTOS
    }
}

// Los dos primeros valores son gestos de cierre y los últimos son umbrales EAR.
// Un perfil incompleto no debe desplazar las mediciones de un ojo al otro.
internal fun leerPerfil(texto:String?):List<Float>{
    val valores=texto?.split(",")?.map{it.toFloatOrNull()}
    return if(valores!=null && valores.size==4 && valores.all{it!=null && it.isFinite() && it>=0f})
        valores.requireNoNulls()
    else listOf(.7f,.7f,.2f,.2f)
}
