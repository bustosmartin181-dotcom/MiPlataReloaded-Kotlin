package com.miplata.reloaded.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miplata.reloaded.nucleo.*
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.roundToInt

/* =====================================================================
   MI PLATA VIVA — la pantalla principal es una charla con tu plata.
   Arriba, un orbe que respira con lo que te queda hoy (verde, naranja o rojo).
   Las tarjetas emergentes aparecen solas cuando hacen falta y se descartan deslizando.
   ===================================================================== */

/** Un mensaje de la charla. [opciones]: respuestas de un toque que propone la app. */
data class Burbuja(val id: Long, val deVos: Boolean, val texto: String, val tarjeta: TarjetaCharla? = null,
                   val opciones: List<String> = emptyList(), val pensando: Boolean = false)

sealed interface TarjetaCharla {
    /** tipo: 0 gasto · 1 entrada · 2 me deben */
    data class Movido(val movId: Long?, val monto: Double, val nota: String, val tipo: Int, val efectivo: Boolean, val cat: String?) : TarjetaCharla
    data class Resumen(val queda: Double, val manana: Double?, val fraccion: Float) : TarjetaCharla
}

/** Lo que la charla puede hacer con tus datos (lo arma MainActivity, que tiene el Almacén). */
class AccionesViva(
    val anotar: (Intencion) -> Long?,
    val borrar: (Long) -> Unit,
    val editar: (Long) -> Unit,
    val ir: (Lugar) -> Unit,
    val tema: (String) -> Unit,
    val formulario: () -> Unit,
    val dictar: () -> Unit,
    val estado: () -> Estado?,
    /** null = no hay clave de Gemini cargada */
    val gemini: suspend (String, List<com.miplata.reloaded.ia.Gemini.Mensaje>) -> String?,
    val yaPase: (Double) -> Unit = {}, val dejar: (Double) -> Unit = {}, val abrirMP: () -> Unit = {},
    val periodoNuevo: () -> Unit = {}, val ojo: () -> Unit = {}, val mas: () -> Unit = {}, val taller: () -> Unit = {},
)

/** La charla vive acá: sobrevive a pasar de página (Días ↔ Charla ↔ Plan). */
object Conversacion {
    val burbujas = mutableStateListOf<Burbuja>()
    var saludoDe by mutableStateOf("")
    private var proximoId = 1L
    private var ultimo: Pair<Long, String>? = null
    private fun id() = proximoId++

    fun decir(t: String, tarjeta: TarjetaCharla? = null, opciones: List<String> = emptyList()) {
        burbujas += Burbuja(id(), false, t, tarjeta, opciones)
    }

    /** Saludo del día con una pregunta, según la hora y lo que pasó (la app pregunta, no solo contesta). */
    fun saludar(S: Estado, nombre: String) {
        val hoy = Fechas.hoy()
        if (saludoDe == hoy && burbujas.isNotEmpty()) return
        saludoDe = hoy
        val c = Nucleo.calcular(S, hoy)
        val h = LocalTime.now().hour
        val saludo = when { h < 6 -> "Buenas noches"; h < 13 -> "Buen día"; h < 20 -> "Buenas tardes"; else -> "Buenas noches" }
        val movsHoy = S.spent.count { it.date == hoy && !it.esMeta }
        val ayer = Fechas.iso(Fechas.dia(hoy) - 1)
        val movsAyer = S.spent.count { it.date == ayer && !it.esMeta }
        val ayerEnPeriodo = Fechas.dia(ayer) >= Fechas.dia(S.start)
        val base = "$saludo, $nombre. " + if (c.quedaHoy >= 0) "Hoy tenés ${dinero(c.quedaHoy)} para gastar." else "Hoy te pasaste ${dinero(-c.quedaHoy)}."
        when {
            c.quedaHoy < 0 -> decir("$base ¿Querés ver cómo te queda mañana?", opciones = listOf("¿Y mañana?", "Mostrame los días"))
            movsHoy == 0 && h >= 14 -> decir("$base Todavía no anotaste nada hoy. ¿Gastaste algo?", opciones = listOf("No gasté nada", "Sí, anoto un gasto"))
            movsAyer == 0 && ayerEnPeriodo && h < 14 && S.spent.isNotEmpty() -> decir("$base Ayer no anotaste nada. ¿Fue así?", opciones = listOf("Sí, no gasté", "Me olvidé de anotar"))
            h >= 20 -> decir("$base ¿Cómo te fue hoy? Si te falta anotar algo, decímelo.", opciones = listOf("Ya anoté todo", "¿Cuánto me queda?"))
            else -> decir("$base ¿Anotamos algo?", opciones = listOf("¿Cuánto me queda?", "Mostrame los días", "¿Qué podés hacer?"))
        }
    }

    /** Respuestas a las opciones que propone la misma app */
    private val RESPUESTAS = mapOf(
        "no gaste nada" to "¡Bien ahí! Un día sin gastar suma a tu racha 🔥",
        "si, no gaste" to "Perfecto 👌 Entonces ayer quedó todo para adelante.",
        "ya anote todo" to "¡Genial! Que descanses 😴",
    )

    fun enviar(texto: String, a: AccionesViva, nombre: String, alcance: kotlinx.coroutines.CoroutineScope) {
        val t = texto.trim()
        if (t.isEmpty()) return
        burbujas += Burbuja(id(), true, t)
        val norm = Charla.normal(t)
        RESPUESTAS[norm]?.let { decir(it); return }
        if (norm == "si, anoto un gasto" || norm == "me olvide de anotar") {
            decir("Dale. Escribime el monto y en qué (\"3000 nafta\"), dictámelo con el 🎤 o tocá + para el formulario completo.")
            return
        }
        when (val i = Charla.entender(t)) {
            is Intencion.Gasto, is Intencion.Entrada, is Intencion.MeDeben -> {
                val idMov = a.anotar(i)
                val S = a.estado() ?: return
                val c = Nucleo.calcular(S, Fechas.hoy())
                val (monto, nota, tipo, ef, cat) = when (i) {
                    is Intencion.Gasto -> Cinco(i.monto, i.nota.ifBlank { i.categoria ?: "Gasto" }, 0, i.efectivo, i.categoria)
                    is Intencion.Entrada -> Cinco(i.monto, i.nota.ifBlank { "Entrada" }, 1, i.efectivo, null)
                    is Intencion.MeDeben -> Cinco(i.monto, i.nota.ifBlank { "Te deben" }, 2, false, null)
                    else -> return
                }
                if (idMov != null) ultimo = idMov to nota
                val cola = if (c.quedaHoy >= 0) "Te quedan ${dinero(c.quedaHoy)} para hoy."
                    else "Te pasaste ${dinero(-c.quedaHoy)} hoy" + (c.manana?.let { ", pero mañana se acomoda: vas a tener ${dinero(it)}." } ?: ".")
                decir(when (tipo) {
                    0 -> "Anotado: $nota, ${dinero(monto)}" + (if (ef) " en efectivo" else "") + ". $cola"
                    1 -> "¡Bien! Entraron ${dinero(monto)}. $cola"
                    else -> "Anotado en Me deben: $nota, ${dinero(monto)}. Cuando te pague, avisame o tocá \"Me deben\"."
                }, TarjetaCharla.Movido(idMov, monto, nota, tipo, ef, cat))
            }
            Intencion.Queda -> {
                val S = a.estado() ?: return
                val c = Nucleo.calcular(S, Fechas.hoy())
                val pres = c.quedaHoy + c.gastoHoy
                val fr = if (pres > 0) (c.quedaHoy / pres).coerceIn(0.0, 1.0).toFloat() else 0f
                decir(if (c.quedaHoy >= 0) "Hoy te quedan ${dinero(c.quedaHoy)}. Llevás gastado ${dinero(c.gastoHoy)}." else "Hoy te pasaste ${dinero(-c.quedaHoy)}.",
                    TarjetaCharla.Resumen(c.quedaHoy, c.manana, fr), listOf("¿Y mañana?", "Mostrame los días"))
            }
            Intencion.Manana -> {
                val S = a.estado() ?: return
                val c = Nucleo.calcular(S, Fechas.hoy())
                decir(c.manana?.let { m -> "Si no gastás más hoy, mañana vas a tener ${dinero(m)}." +
                    (if (c.quedaHoy > 0) " Cada peso que no gastes hoy pasa para mañana." else "") }
                    ?: "Hoy es el último día del período. Cuando cobres, empezamos el nuevo.")
            }
            is Intencion.Ir -> {
                decir(when (i.adonde) {
                    Lugar.PLAN -> "Te muestro el plan 👉"; Lugar.DIAS -> "👈 Acá están los días del período"
                    Lugar.OBJETIVO -> "👈 Poné tu objetivo por día"; Lugar.MAS -> "Abro los ajustes ⚙️"
                    Lugar.FONDO -> "Tu fondo de ahorro 🐷"; Lugar.CUENTAS -> "Comparemos con tus cuentas 💙"
                    Lugar.RESUMEN -> "Armé el resumen para compartir 📤"; Lugar.TALLER -> "Compras del taller 🔧"
                    Lugar.MEDEBEN -> "Esto es lo que te deben 🤝"; Lugar.MOVIMIENTOS -> "Tus gastos y entradas 🧾"
                    Lugar.IA -> "Abro el asistente de Gemini ✨"; Lugar.PERIODO -> "¡Vamos con el período nuevo! 🎉"
                })
                a.ir(i.adonde)
            }
            is Intencion.Tema -> { a.tema(i.tema); decir(when (i.tema) { "oscuro" -> "Listo, modo oscuro 🌙"; "claro" -> "Listo, modo claro ☀️"; else -> "Listo, el tema sigue al teléfono" }) }
            Intencion.Deshacer -> {
                val u = ultimo
                if (u == null) decir("No tengo nada para deshacer. Para borrar otro movimiento, buscalo en los días 👈")
                else { a.borrar(u.first); ultimo = null; decir("Deshecho: borré \"${u.second}\".") }
            }
            Intencion.Ayuda -> decir(Charla.AYUDA, opciones = listOf("¿Cuánto me queda?", "Gasté 5000 en súper"))
            is Intencion.Otra -> {
                val espera = Burbuja(id(), false, "Pensando…", pensando = true)
                burbujas += espera
                val historial = burbujas.filter { !it.pensando }.takeLast(10).map { com.miplata.reloaded.ia.Gemini.Mensaje(it.deVos, it.texto) }
                alcance.launch {
                    val r = runCatching { a.gemini(i.texto, historial) }.getOrElse { "No pude preguntarle a Gemini: ${it.message ?: "sin conexión"}." }
                    val k = burbujas.indexOfFirst { it.id == espera.id }
                    val texto = r ?: "Eso no lo entendí 🤔. Si querés charlar de cualquier cosa, cargá tu clave de Gemini en Ajustes ⚙️. Mientras tanto probá con \"gasté 5000 en súper\" o \"¿cuánto me queda?\"."
                    val nueva = Burbuja(espera.id, false, texto, opciones = if (r == null) listOf("¿Qué podés hacer?") else emptyList())
                    if (k >= 0) burbujas[k] = nueva else burbujas += nueva
                }
            }
        }
    }
    private data class Cinco(val a: Double, val b: String, val c: Int, val d: Boolean, val e: String?)
}

/* ---------------------------------------------------------------- */

@Composable
fun PantallaViva(S: Estado, nombre: String, taller: Taller, a: AccionesViva,
                 avisoCopia: (@Composable () -> Unit)? = null, alPagina: (Int) -> Unit = {}) {
    val k = LocalColores.current
    val ctx = LocalContext.current
    val hoy = Fechas.hoy()
    val c = Nucleo.calcular(S, hoy)
    val (clase, _) = Nucleo.semaforo(c, S)
    val alcance = rememberCoroutineScope()
    LaunchedEffect(Unit) { Conversacion.saludar(S, nombre) }

    val lista = rememberLazyListState()
    LaunchedEffect(Conversacion.burbujas.size) { if (Conversacion.burbujas.isNotEmpty()) lista.animateScrollToItem(Conversacion.burbujas.size - 1) }
    var texto by remember { mutableStateOf("") }
    val compacto = Conversacion.burbujas.size > 3 || texto.isNotEmpty()

    Column(Modifier.fillMaxSize().imePadding()) {
        /* ---------- Arriba ---------- */
        val racha = Nucleo.rachaEnVerde(S, hoy)
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mi Plata Viva", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = k.verde, letterSpacing = 0.3.sp)
                Text(Fechas.nombreDia(Fechas.dia(hoy)).replaceFirstChar { it.uppercase() } + " " + Fechas.diaYMes(hoy) +
                    " · faltan ${c.faltan} días", fontSize = 12.sp, color = k.suave)
            }
            if (racha.racha > 0) Row(Modifier.background(k.verdeClaro, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocalFireDepartment, "Días seguidos en verde", tint = k.verde, modifier = Modifier.size(16.dp))
                Text(" ${racha.racha}", color = k.verde, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            if (S.ocultar) IconButton(onClick = a.ojo) { Icon(if (Privacidad.oculto) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Mostrar u ocultar montos", tint = k.suave) }
            IconButton(onClick = a.mas) { Icon(Icons.Outlined.Settings, "Ajustes", tint = k.suave) }
        }

        /* ---------- El orbe ---------- */
        Orbe(c, clase, compacto) { alPagina(0) }

        /* ---------- Tarjetas emergentes ---------- */
        MazoEmergentes(emergentes(S, c, taller, a, avisoCopia, ctx))

        /* ---------- La charla ---------- */
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = lista,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Conversacion.burbujas, key = { it.id }) { b -> Box(Modifier.animateItem()) { VerBurbuja(b, a) } }
        }

        /* ---------- Respuestas de un toque ---------- */
        val ultima = Conversacion.burbujas.lastOrNull()
        val opciones = ultima?.takeIf { !it.deVos }?.opciones?.takeIf { it.isNotEmpty() }
            ?: (listOf("¿Cuánto me queda?", "Me deben", "Mis cuentas", "Movimientos", "Resumen") + (if (taller.activos.isNotEmpty()) listOf("Taller") else emptyList()))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            opciones.forEach { o ->
                Text(o, Modifier.clip(RoundedCornerShape(50)).background(k.tarjeta).border(1.dp, k.verde.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .clickable { Conversacion.enviar(o, a, nombre, alcance) }.padding(horizontal = 12.dp, vertical = 7.dp),
                    fontSize = 13.sp, color = k.verde, fontWeight = FontWeight.SemiBold)
            }
        }

        /* ---------- Escribir o dictar ---------- */
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Redondo(Icons.Outlined.Add, "Formulario completo", k.superficie2, k.texto, 44, Modifier.demo("fab", a.formulario), a.formulario)
            Box(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(k.tarjeta).border(1.dp, k.linea, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (texto.isEmpty()) Text("Gasté 3000 en nafta…", color = k.suave, fontSize = 15.sp)
                BasicTextField(texto, { texto = it }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = TextStyle(color = k.texto, fontSize = 15.sp, fontFamily = Jakarta), cursorBrush = SolidColor(k.verde),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { Conversacion.enviar(texto, a, nombre, alcance); texto = "" }))
            }
            AnimatedContent(texto.isBlank(), label = "enviar") { vacio ->
                if (vacio) Redondo(Icons.Outlined.Mic, "Dictar", k.verde, k.sobreVerde, 48, Modifier.demo("an.dictar", a.dictar), a.dictar)
                else Redondo(Icons.Outlined.ArrowUpward, "Enviar", k.verde, k.sobreVerde, 48) { Conversacion.enviar(texto, a, nombre, alcance); texto = "" }
            }
        }
    }
}

@Composable
private fun Redondo(icono: ImageVector, desc: String, fondo: Color, tinta: Color, tam: Int, modifier: Modifier = Modifier, alTocar: () -> Unit) {
    Box(modifier.size(tam.dp).clip(CircleShape).background(fondo).clickable(onClick = alTocar), contentAlignment = Alignment.Center) {
        Icon(icono, desc, tint = tinta, modifier = Modifier.size((tam * 0.48f).dp))
    }
}

/** El orbe: respira despacio, con un aro que late. Verde si vas bien, naranja si queda poco, rojo si te pasaste.
    Cuando la charla crece se achica, para dejar lugar. */
@Composable
fun Orbe(c: Calculo, clase: String, compacto: Boolean, alTocar: () -> Unit) {
    val k = LocalColores.current
    val pasePoco = sePasoPoco(c.quedaHoy, c.gastoHoy)
    val color by animateColorAsState(when { clase == "neg" && pasePoco -> k.naranja; clase == "neg" -> k.rojo; clase == "warn" -> k.naranja; else -> k.verde },
        tween(700), label = "orbe")
    val sobre = if (clase == "") k.sobreVerde else Color.White
    val tam by animateDpAsState(if (compacto) 118.dp else 188.dp, spring(dampingRatio = 0.7f, stiffness = 300f), label = "tam")
    val inf = rememberInfiniteTransition(label = "respira")
    val respira by inf.animateFloat(0.97f, 1.03f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "r")
    val onda by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "o")
    val numero = numeroAnimado(Math.abs(c.quedaHoy))
    Box(Modifier.fillMaxWidth().padding(vertical = if (compacto) 4.dp else 12.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(tam + 36.dp).clickable(onClick = alTocar).demo("hoy.hero"), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                drawCircle(color.copy(alpha = 0.22f * (1f - onda)), r * (0.78f + 0.22f * onda))
                drawCircle(color.copy(alpha = 0.10f), r * 0.86f)
            }
            Box(Modifier.size(tam).scale(respira).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (c.quedaHoy < 0) "te pasaste hoy" else "te queda hoy", color = sobre.copy(alpha = 0.85f), fontSize = if (compacto) 11.sp else 13.sp)
                    Text(dinero(numero), color = sobre, fontSize = if (compacto) 22.sp else 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, maxLines = 1)
                    if (!compacto) c.manana?.let { Text("mañana ${dinero(it)}", color = sobre.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun VerBurbuja(b: Burbuja, a: AccionesViva) {
    val k = LocalColores.current
    /* entra con un saltito */
    val entra = remember { Animatable(if (b.deVos) 1f else 0.85f) }
    LaunchedEffect(Unit) { entra.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 400f)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (b.deVos) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
        if (!b.deVos) {
            Box(Modifier.padding(end = 6.dp, bottom = 4.dp).size(22.dp).clip(CircleShape).background(k.verde), contentAlignment = Alignment.Center) {
                Text("$", color = k.sobreVerde, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
        }
        Column(Modifier.widthIn(max = 300.dp).graphicsLayer { scaleX = entra.value; scaleY = entra.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (b.deVos) 1f else 0f, 1f) },
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val forma = if (b.deVos) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
            if (b.pensando) PuntosPensando()
            else Text(b.texto, Modifier.clip(forma).background(if (b.deVos) k.verde else k.tarjeta)
                .then(if (b.deVos) Modifier else Modifier.border(1.dp, k.linea, forma)).padding(horizontal = 14.dp, vertical = 10.dp),
                color = if (b.deVos) k.sobreVerde else k.texto, fontSize = 15.sp, lineHeight = 21.sp)
            b.tarjeta?.let { TarjetaEnCharla(it, a) }
        }
    }
}

@Composable
private fun PuntosPensando() {
    val k = LocalColores.current
    val inf = rememberInfiniteTransition(label = "pensando")
    Row(Modifier.clip(RoundedCornerShape(20.dp)).background(k.tarjeta).border(1.dp, k.linea, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(3) { i ->
            val y by inf.animateFloat(0f, -5f, infiniteRepeatable(tween(420, delayMillis = i * 140), RepeatMode.Reverse), label = "p$i")
            Box(Modifier.offset { IntOffset(0, y.roundToInt()) }.size(7.dp).clip(CircleShape).background(k.suave))
        }
    }
}

/** Las tarjetitas que vienen con una respuesta: el gasto anotado (con deshacer/editar) o el resumen del día. */
@Composable
private fun TarjetaEnCharla(t: TarjetaCharla, a: AccionesViva) {
    val k = LocalColores.current
    var hecho by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(forma).background(k.tarjeta).border(1.dp, k.verde.copy(alpha = 0.3f), forma).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (t) {
            is TarjetaCharla.Movido -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (ic, tinte) = when (t.tipo) { 1 -> Icons.Outlined.SouthWest to k.verde; 2 -> Icons.Outlined.People to k.naranja; else -> Icons.Outlined.Receipt to k.suave }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(k.superficie2), contentAlignment = Alignment.Center) { Icon(ic, null, tint = tinte, modifier = Modifier.size(18.dp)) }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(t.nota, fontWeight = FontWeight.SemiBold, color = if (hecho) k.suave else k.texto)
                        Text(listOfNotNull("Hoy", t.cat, if (t.efectivo) "efectivo" else if (t.tipo != 2) "MP" else "te lo deben").joinToString(" · "),
                            fontSize = 12.sp, color = k.suave, maxLines = 1)
                    }
                    Text((if (t.tipo == 1) "+" else if (t.tipo == 0) "−" else "") + dinero(t.monto), fontWeight = FontWeight.ExtraBold,
                        color = when { hecho -> k.suave; t.tipo == 1 -> k.verde; else -> k.texto })
                }
                if (hecho) Text("Deshecho", fontSize = 12.sp, color = k.suave)
                else if (t.movId != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { a.borrar(t.movId); hecho = true; Conversacion.decir("Listo, lo borré.") }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) { Text("Deshacer", fontSize = 13.sp) }
                    TextButton(onClick = { a.editar(t.movId) }) { Text("Editar", fontSize = 13.sp) }
                }
            }
            is TarjetaCharla.Resumen -> {
                Text(if (t.queda >= 0) "Te queda hoy" else "Te pasaste hoy", fontSize = 13.sp, color = k.suave)
                Text(dinero(Math.abs(t.queda)), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = if (t.queda >= 0) k.verde else k.rojo)
                val barra by animateFloatAsState(t.fraccion, tween(900), label = "barra")
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(k.superficie2)) {
                    Box(Modifier.fillMaxWidth(barra).fillMaxHeight().clip(RoundedCornerShape(50)).background(if (t.queda >= 0) k.verde else k.rojo))
                }
                t.manana?.let { Text("Mañana: ${dinero(it)}", fontSize = 13.sp, color = k.texto, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

/* ---------------- Tarjetas emergentes ---------------- */

/** Una tarjeta que aparece sola. [id] sirve para no volver a mostrarla hoy si la descartás. */
class Emergente(val id: String, val contenido: @Composable (cerrar: () -> Unit) -> Unit)

private object Descartadas {
    var version by mutableIntStateOf(0)
    fun lista(ctx: android.content.Context): Set<String> = ctx.getSharedPreferences("emergentes", 0).getStringSet("hoy", emptySet())!!
        .filter { it.endsWith("@" + Fechas.hoy()) }.toSet()
    fun descartar(ctx: android.content.Context, id: String) {
        ctx.getSharedPreferences("emergentes", 0).edit().putStringSet("hoy", lista(ctx) + "$id@${Fechas.hoy()}").apply(); version++
    }
}

/** Arma las tarjetas que tocan ahora, de la más urgente a la menos. */
@Composable
fun emergentes(S: Estado, c: Calculo, taller: Taller, a: AccionesViva, avisoCopia: (@Composable () -> Unit)?, ctx: android.content.Context): List<Emergente> {
    val hoy = Fechas.hoy()
    val l = mutableListOf<Emergente>()
    /* Compras del taller: en el horario del desayuno o la merienda (se revisa cada 30 segundos) */
    var hora by remember { mutableStateOf(horaAhora()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); hora = horaAhora() } }
    val turno = taller.turno(hoy); val desde = taller.ventana(hoy)?.first; val hasta = taller.horaCobro(hoy)
    if (turno != null && desde != null && hasta != null && taller.activos.isNotEmpty() && !S.demo &&
        Taller.minutos(hora) >= Taller.minutos(desde) && Taller.minutos(hora) <= Taller.minutos(hasta))
        l += Emergente("taller") { CartelTaller(turno, taller, hoy, a.taller, hayCompra = taller.hayCompraDe(hoy, S.hayCompraTaller(hoy))) }

    /* Para pasar a tu reserva (de noche se suma lo de hoy) */
    if (c.fondo.activo) {
        val anteriores = Nucleo.faltaPasar(S, c)
        val (hA, mA) = S.resHora.split(":").map { it.toIntOrNull() ?: 0 }.let { (it.getOrElse(0) { 22 }) to (it.getOrElse(1) { 0 }) }
        val ahora = LocalTime.now()
        val deNoche = ahora >= LocalTime.of(hA.coerceIn(0, 23), mA.coerceIn(0, 59)).minusHours(2) && ahora.hour >= 12
        val conHoy = anteriores + (if (deNoche) c.fondo.hoySuma else 0.0)
        if (conHoy >= 1) l += Emergente("reserva") { cerrar ->
            CartaEmergente(Icons.Outlined.Savings, "Pasá ${dinero(conHoy)} a tu reserva",
                if (anteriores >= 1 && deNoche && c.fondo.hoySuma >= 1) "${dinero(anteriores)} de días anteriores + ${dinero(c.fondo.hoySuma)} de hoy" else "Es lo que fue a tu fondo y sigue en Mercado Pago",
                "Ya lo pasé", { a.yaPase(conHoy); cerrar() }, "Abrir MP", a.abrirMP)
        }
    }
    /* Cerca del cobro */
    val alFin = Fechas.dia(S.end) - Fechas.dia(hoy)
    if (alFin <= 2) l += Emergente("periodo") { cerrar ->
        CartaEmergente(Icons.Outlined.Celebration, if (alFin <= 0) "¿Ya cobraste?" else "Cobrás el ${Fechas.diaYMes(S.end)}",
            "Cuando cobres, empezamos el período nuevo juntos.", "Empezar", { a.periodoNuevo(); cerrar() }, "Después", cerrar)
    }
    /* IPC: toca actualizar un gasto */
    val conocidos = Ipc.conocidos(ctx)
    S.items.filter { Ipc.de(it)?.let { d -> Ipc.toca(d, hoy, conocidos) } == true }.forEach { it ->
        l += Emergente("ipc-${it.n}") { cerrar ->
            CartaEmergente(Icons.Outlined.TrendingUp, "Toca actualizar: ${it.n}", "Salió la inflación. Calculá el monto nuevo desde ${mesYAnio(Ipc.de(it)!!.prox)}.",
                "Calcular", { a.ir(Lugar.PLAN) }, "Después", cerrar)
        }
    }
    /* Copia de seguridad */
    if (avisoCopia != null) l += Emergente("copia") { avisoCopia() }
    /* Me deben */
    val deben = deudas(S).filter { it.monto > 0 }
    if (deben.isNotEmpty()) l += Emergente("deben-${deben.size}") { cerrar ->
        CartaEmergente(Icons.Outlined.People, "Te deben ${dinero(deben.sumOf { it.monto })}",
            if (deben.size == 1) "Una cuenta pendiente: ${deben[0].nota.ifBlank { "sin detalle" }}" else "${deben.size} cuentas pendientes",
            "Ver", { a.ir(Lugar.MEDEBEN) }, "Después", cerrar)
    }
    /* Te queda poco */
    val pres = c.quedaHoy + c.gastoHoy
    if (c.quedaHoy >= 0 && pres > 0 && c.quedaHoy < pres * 0.2 && c.gastoHoy > 0) l += Emergente("poco") { cerrar ->
        CartaEmergente(Icons.Outlined.WarningAmber, "Te queda poco para hoy", "Quedan ${dinero(c.quedaHoy)}. Lo que no gastes pasa a mañana.",
            "Entendido", cerrar, null, null)
    }
    return l
}

@Composable
private fun CartaEmergente(icono: ImageVector, titulo: String, texto: String, boton: String, alBoton: () -> Unit, boton2: String?, alBoton2: (() -> Unit)?) {
    val k = LocalColores.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(k.verdeClaro), contentAlignment = Alignment.Center) { Icon(icono, null, tint = k.verde, modifier = Modifier.size(22.dp)) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(titulo, fontWeight = FontWeight.Bold, color = k.texto, fontSize = 15.sp)
                Text(texto, fontSize = 13.sp, color = k.suave, lineHeight = 18.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = alBoton, Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) { Text(boton) }
            if (boton2 != null && alBoton2 != null) OutlinedButton(onClick = alBoton2, Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) { Text(boton2) }
        }
    }
}

/** El mazo: se ve una tarjeta por vez, con las otras asomando atrás. Deslizala a un costado para descartarla por hoy. */
@Composable
fun MazoEmergentes(todas: List<Emergente>) {
    val k = LocalColores.current
    val ctx = LocalContext.current
    Descartadas.version.let { }
    val fuera = remember(Descartadas.version) { Descartadas.lista(ctx).map { it.substringBefore("@") }.toSet() }
    val visibles = todas.filter { it.id !in fuera }
    val arriba = visibles.firstOrNull()
    AnimatedContent(arriba?.id, label = "mazo",
        transitionSpec = { (scaleIn(spring(0.55f, 380f), 0.8f) + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut()) }) { id ->
        val e = visibles.firstOrNull { it.id == id } ?: return@AnimatedContent
        val alcance = rememberCoroutineScope()
        val dx = remember { Animatable(0f) }
        fun cerrar() = Descartadas.descartar(ctx, e.id)
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
            /* las que esperan atrás asoman abajo */
            if (visibles.size > 1) Box(Modifier.matchParentSize().padding(horizontal = 12.dp).offset(y = 7.dp)
                .clip(RoundedCornerShape(22.dp)).background(k.verdeClaro))
            Column(Modifier.fillMaxWidth().offset { IntOffset(dx.value.roundToInt(), 0) }.graphicsLayer { rotationZ = dx.value / 40f; alpha = 1f - (Math.abs(dx.value) / 900f).coerceIn(0f, 0.6f) }
                .draggable(rememberDraggableState { d -> alcance.launch { dx.snapTo(dx.value + d) } }, Orientation.Horizontal,
                    onDragStopped = { v -> if (Math.abs(dx.value) > 220 || Math.abs(v) > 1800) { dx.animateTo(if (dx.value > 0) 1400f else -1400f, tween(220)); cerrar() } else dx.animateTo(0f, spring()) })
                .clip(RoundedCornerShape(22.dp)).background(k.tarjeta).border(1.5.dp, k.verde.copy(alpha = 0.35f), RoundedCornerShape(22.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (visibles.size > 1) Text("1 de ${visibles.size} · deslizá para pasar", fontSize = 11.sp, color = k.suave)
                e.contenido { cerrar() }
            }
        }
    }
}
