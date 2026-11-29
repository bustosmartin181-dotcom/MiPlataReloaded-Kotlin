package com.miplata.reloaded.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miplata.reloaded.nucleo.*
import java.time.LocalTime

/** Qué sub-vista está elegida en cada pantalla (queda acá para que la demo automática también la pueda cambiar). */
object Vistas {
    /** PULSO: 0 Hoy · 1 Días · 2 Objetivo */
    var pulso by mutableIntStateOf(0)
    /** PLAN: 0 Compromisos · 1 Objetivos · 2 Herramientas */
    var plan by mutableIntStateOf(0)
}

/** PULSO: la pantalla principal. Junta lo que antes era Hoy + Días + el objetivo por día. */
@Composable
fun PantallaPulso(S: Estado, nombre: String, alTocarMovimiento: (Movimiento) -> Unit,
                  alAbrirFondo: () -> Unit = {}, alAbrirCuentas: () -> Unit = {}, alYaPase: (Double) -> Unit = {}, alDejarEnDisponible: (Double) -> Unit = {}, alAbrirMP: () -> Unit = {},
                  alCobrar: (Deuda, Cobro) -> Unit = { _, _ -> }, alNoPagaron: (Deuda) -> Unit = {}, alDevolviFavor: (Deuda) -> Unit = {}, alAbrirPersona: (GrupoTaller) -> Unit = {},
                  alPeriodoNuevo: () -> Unit = {}, alIrAPlan: () -> Unit = {},
                  alOjo: () -> Unit = {}, alCompartir: () -> Unit = {}, alSalirDemo: () -> Unit = {}, alReproducirDemo: () -> Unit = {},
                  avisoCopia: (@Composable () -> Unit)? = null, alIA: () -> Unit = {},
                  alAnotar: () -> Unit = {}, alDictar: () -> Unit = {}, alPlanes: () -> Unit = {}, alCobrarSeccion: () -> Unit = {},
                  alObjetivo: (Double) -> Unit = {}, alRecalibrar: () -> Unit = {}, alQuitarRecal: () -> Unit = {},
                  taller: Taller = Taller(), alAnotarTaller: () -> Unit = {}, alGuardarTaller: (Taller) -> Unit = {}) {
    val k = LocalColores.current
    val hoy = Fechas.hoy()
    val c = Nucleo.calcular(S, hoy)
    val (clase, _) = Nucleo.semaforo(c, S)
    val racha = Nucleo.rachaEnVerde(S, hoy)
    val debo = deudas(S)
    val cc = Nucleo.conciliar(S, c)
    val scroll = rememberScrollState()

    var contenido by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var tarjetaHoy by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(scroll).onGloballyPositioned { contenido = it }
        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {

        /* ---------- Arriba: saludo + accesos ---------- */
        Row(Modifier.demo("hoy.arriba"), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(saludoSegunHora(LocalTime.now().hour), fontSize = 14.sp, color = k.suave)
                Text(nombre, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = k.texto, letterSpacing = (-0.5).sp, maxLines = 1)
            }
            if (racha.racha > 0) Row(
                Modifier.background(k.verdeClaro, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocalFireDepartment, "Días seguidos en verde", tint = k.verde, modifier = Modifier.size(18.dp))
                Text(" ${racha.racha}", color = k.verde, fontWeight = FontWeight.Bold)
            }
            if (S.ocultar) IconoArriba(if (Privacidad.oculto) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                if (Privacidad.oculto) "Mostrar montos" else "Ocultar montos", alOjo)
            IconoArriba(Icons.Outlined.AutoAwesome, "Preguntale a tu plata", alIA)
            IconoArriba(Icons.Outlined.Share, "Compartir resumen", alCompartir)
        }

        /* ---------- Avisos que aparecen solo cuando corresponde ---------- */
        if (S.demo && !Demo.corriendo) Row(Modifier.fillMaxWidth().background(k.naranja, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("🎬 Modo demo: datos de ejemplo", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Tocá ▶️ para que la demo se reproduzca sola", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
            }
            Button(onClick = alReproducirDemo, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = k.naranja)) { Text("▶️") }
            TextButton(onClick = alSalirDemo, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) { Text("Salir") }
        }
        avisoCopia?.invoke()

        /* Compras del taller: en el horario del desayuno o la merienda aparece solo (se revisa cada 30 segundos) */
        var hora by remember { mutableStateOf(horaAhora()) }
        LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); hora = horaAhora() } }
        val turnoHoy = taller.turno(hoy)
        val desdeTaller = taller.ventana(hoy)?.first
        val hastaTaller = taller.horaCobro(hoy)
        if (turnoHoy != null && desdeTaller != null && hastaTaller != null && taller.activos.isNotEmpty() && !S.demo &&
            Taller.minutos(hora) >= Taller.minutos(desdeTaller) && Taller.minutos(hora) <= Taller.minutos(hastaTaller))
            CartelTaller(turnoHoy, taller, hoy, alAnotarTaller, hayCompra = taller.hayCompraDe(hoy, S.hayCompraTaller(hoy)))

        /* Cerca del cobro: atajo para empezar el período nuevo */
        val diasAlFin = Fechas.dia(S.end) - Fechas.dia(hoy)
        if (diasAlFin <= 2) Row(Modifier.fillMaxWidth().background(k.verdeClaro, RoundedCornerShape(18.dp)).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (diasAlFin <= 0) "¡Ya cobraste!" else "Cobrás el ${Fechas.diaYMes(S.end)}", fontWeight = FontWeight.Bold, color = k.verde)
                Text("Cuando cobres, empezá el período nuevo.", fontSize = 13.sp, color = k.suave)
            }
            Button(onClick = alPeriodoNuevo) { Text("Empezar") }
        }

        /* Aviso de IPC: toca actualizar un gasto */
        val ipcConocidos = Ipc.conocidos(androidx.compose.ui.platform.LocalContext.current)
        S.items.filter { it -> Ipc.de(it)?.let { d -> Ipc.toca(d, hoy, ipcConocidos) } == true }.forEach { it ->
            Row(Modifier.fillMaxWidth().demo("hoy.ipc")
                .then(if (Demo.resaltado == "hoy.ipc") Modifier.border(3.dp, k.naranja, RoundedCornerShape(18.dp)) else Modifier)
                .contorno(18).background(k.tarjeta, RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("📈 Toca actualizar: ${it.n}", fontWeight = FontWeight.Bold, color = k.naranja)
                    Text("Ya salió la inflación que se usa. Calculá el monto nuevo para pagar desde ${mesYAnio(Ipc.de(it)!!.prox)}.", fontSize = 13.sp, color = k.suave)
                }
                TextButton(onClick = alIrAPlan, Modifier.demo("hoy.ipc.ver", alIrAPlan)) { Text("Ver") }
            }
        }

        /* ---------- Hero: cuánto te queda hoy ---------- */
        HeroHoy(S, c, clase, cc)

        /* ---------- Tira de mini tarjetas ---------- */
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val ancho = Modifier.width(150.dp).fillMaxHeight()
            if (c.fondo.activo) Mini("Disponible", dinero(c.fondo.disponible), ancho.clickable(onClick = alAbrirCuentas),
                extra = if (S.rendDispOn && S.rendTasa > 0) "↑ Rinde ${formatoTasa(S.rendTasa)}%" else null, icono = Icons.Outlined.AccountBalanceWallet)
            else Mini("Saldo del período", dinero(c.saldo), ancho.demo("hoy.minis").luz("hoy.minis").clickable(onClick = alAbrirCuentas),
                extra = if (S.rendDispOn && S.rendTasa > 0) "↑ Rinde ${formatoTasa(S.rendTasa)}%" else null, icono = Icons.Outlined.AccountBalanceWallet)
            val ok = cc.hayCuentas && Math.abs(cc.diferencia) < 1
            val casi = cc.hayCuentas && !ok && Math.abs(cc.diferencia) < CASI_COINCIDE
            Mini("Mis cuentas", if (!cc.hayCuentas) "Cargá tu saldo" else if (ok) "Coincide" else if (casi) "Casi coincide" else dinero(cc.diferencia),
                ancho.demo("hoy.cuentas", alAbrirCuentas).luz("hoy.cuentas").clickable(onClick = alAbrirCuentas),
                extra = if (cc.hayCuentas) "En cuentas: ${dinero(cc.total)}" else "para comparar",
                colorValor = if (!cc.hayCuentas) k.suave else if (ok || casi) k.verde else k.naranja, icono = Icons.Outlined.CompareArrows)
            if (c.fondo.activo) Mini("Fondo de ahorro", dinero(c.fondo.total + if (c.fondo.rendEnMP) c.fondo.rend else 0.0),
                ancho.demo("hoy.minis").luz("hoy.minis").clickable(onClick = alAbrirFondo),
                extra = if (S.rendOn && S.rendTasa > 0) "↑ Rinde ${formatoTasa(S.rendTasa)}%" else null, icono = Icons.Outlined.Savings)
            else Mini("Días que faltan", c.faltan.toString(), ancho, extra = "con hoy", icono = Icons.Outlined.CalendarMonth)
            val deben = debo.filter { it.monto > 0 }
            Mini("Me deben", if (deben.isEmpty()) "Nadie" else dinero(deben.sumOf { it.monto }),
                ancho.clickable { Vistas.pulso = 0 },
                extra = if (deben.isEmpty()) "todo al día" else "${deben.size} " + (if (deben.size == 1) "pendiente" else "pendientes"),
                colorValor = if (deben.isEmpty()) k.suave else k.texto, icono = Icons.Outlined.People)
        }

        /* ---------- Hoy · Días · Objetivo ---------- */
        SelectorPildora(listOf("Hoy", "Días", "Objetivo"), Vistas.pulso, { Vistas.pulso = it }, clave = "pulso")

        when (Vistas.pulso) {
            1 -> ListaDias(S, c, alTocarMovimiento) { tarjetaHoy = it }
            2 -> Box(Modifier.demo("dias.objetivo")) { TarjetaObjetivo(S, alObjetivo, alRecalibrar, alQuitarRecal) }
            else -> VistaHoy(S, c, debo, alTocarMovimiento, alYaPase, alDejarEnDisponible, alAbrirMP, alCobrar, alNoPagaron, alDevolviFavor,
                alAbrirPersona, alAbrirFondo, alAnotar, alDictar, alPlanes, alIA, alCompartir, alCobrarSeccion, taller, alGuardarTaller)
        }
    }

    /* Al pasar a "Días", la lista arranca mostrando el día de hoy */
    LaunchedEffect(Vistas.pulso, tarjetaHoy) {
        val col = contenido; val h = tarjetaHoy
        if (Vistas.pulso == 1 && !Demo.corriendo && col != null && h != null && h.isAttached && col.isAttached)
            scroll.animateScrollTo((col.localPositionOf(h, androidx.compose.ui.geometry.Offset.Zero).y - 140).toInt().coerceAtLeast(0))
    }
}

@Composable
private fun IconoArriba(icono: ImageVector, texto: String, alTocar: () -> Unit) {
    val k = LocalColores.current
    Box(Modifier.padding(start = 6.dp).size(40.dp).clip(CircleShape).background(k.tarjeta).contorno(40).clickable(onClick = alTocar),
        contentAlignment = Alignment.Center) { Icon(icono, texto, tint = k.texto, modifier = Modifier.size(20.dp)) }
}

/** La tarjeta grande: el color sigue al semáforo (verde, naranja si te pasaste poco, rojo si te pasaste bastante). */
@Composable
private fun HeroHoy(S: Estado, c: Calculo, clase: String, cc: Nucleo.Conciliacion) {
    val k = LocalColores.current
    val presupuesto = c.quedaHoy + c.gastoHoy
    val fraccion = if (presupuesto > 0) (c.quedaHoy / presupuesto).coerceIn(0.0, 1.0).toFloat() else 0f
    val pasado = c.quedaHoy < 0
    val pasePoco = sePasoPoco(c.quedaHoy, c.gastoHoy)
    val base = when { clase == "neg" && pasePoco -> k.naranja; clase == "neg" -> k.rojo; clase == "warn" -> k.naranja; else -> k.verde }
    val sobre = if (clase == "") k.sobreVerde else Color.White
    val fondoAnim by androidx.compose.animation.animateColorAsState(base, androidx.compose.animation.core.tween(600), label = "hero")
    val forma = RoundedCornerShape(28.dp)
    Column(Modifier.fillMaxWidth().demo("hoy.hero").clip(forma)
        .background(Brush.linearGradient(listOf(fondoAnim, fondoAnim.copy(alpha = 0.86f))))
        .padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (pasado) "Hoy te pasaste" else "Te queda para hoy", Modifier.weight(1f), color = sobre.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(if (c.faltan == 1) "Último día" else "Faltan ${c.faltan} días", color = sobre.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.background(sobre.copy(alpha = 0.16f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        val numero = numeroAnimado(Math.abs(c.quedaHoy))
        Text(if (pasado) dinero(numero) else dineroCentavos(numero), color = sobre, fontSize = 42.sp, fontFamily = Jakarta,
            fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
        val barra by androidx.compose.animation.core.animateFloatAsState(fraccion, androidx.compose.animation.core.tween(900), label = "barra")
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(sobre.copy(alpha = 0.22f))) {
            Box(Modifier.fillMaxWidth(barra).fillMaxHeight().clip(RoundedCornerShape(50)).background(sobre))
        }
        /* Idea de Mariela: la plata general que tenés en cuentas, que baja con cada gasto. Sin Mis cuentas, el presupuesto. */
        val gastoTxt = if (c.gastoHoy < 0) "entró ${dinero(-c.gastoHoy)}" else "gastaste ${dinero(c.gastoHoy)}"
        Text((if (cc.hayCuentas) "En cuentas ${dinero(cc.total)}" else "Presupuesto ${dinero(presupuesto)}") + " · " + gastoTxt,
            color = sobre.copy(alpha = 0.85f), fontSize = 14.sp)
        c.manana?.let {
            val luz = Demo.resaltado == "hoy.manana"
            val descuenta = pasado && c.baseManana != null && it < c.baseManana - 0.5
            Text((if (descuenta) "Se descuenta de mañana: vas a tener " else "Mañana vas a tener ") + dinero(it), Modifier.demo("hoy.manana")
                .then(if (luz) Modifier.border(3.dp, sobre, RoundedCornerShape(10.dp)).background(sobre.copy(alpha = 0.18f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp) else Modifier),
                color = sobre, fontSize = if (luz) 21.sp else 16.sp, fontWeight = if (luz) FontWeight.Bold else FontWeight.SemiBold)
        }
        if (c.reparteHoy && c.faltan > 1 && c.quedaHoy >= 1)
            Text("Lo que no gastes hoy se reparte: +${dinero(c.quedaHoy / (c.faltan - 1))} por día en los ${c.faltan - 1} días que quedan", color = sobre.copy(alpha = 0.85f), fontSize = 13.sp)
        else if (c.fondo.activo && c.fondo.hoySuma > 0)
            Text("Lo que no gastes hoy va a tu fondo: ${dinero(c.fondo.hoySuma)}", color = sobre.copy(alpha = 0.85f), fontSize = 13.sp)
        Text("Base del día ${dinero(c.baseHoy)} · faltan ${c.faltan} días con hoy", color = sobre.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}

/** Sub-vista "Hoy": me deben, fondo, reserva, accesos, gastos y entradas, frase. */
@Composable
private fun VistaHoy(S: Estado, c: Calculo, debo: List<Deuda>, alTocarMovimiento: (Movimiento) -> Unit,
                     alYaPase: (Double) -> Unit, alDejarEnDisponible: (Double) -> Unit, alAbrirMP: () -> Unit,
                     alCobrar: (Deuda, Cobro) -> Unit, alNoPagaron: (Deuda) -> Unit, alDevolviFavor: (Deuda) -> Unit,
                     alAbrirPersona: (GrupoTaller) -> Unit, alAbrirFondo: () -> Unit,
                     alAnotar: () -> Unit, alDictar: () -> Unit, alPlanes: () -> Unit, alIA: () -> Unit, alCompartir: () -> Unit, alCobrarSeccion: () -> Unit,
                     taller: Taller, alGuardarTaller: (Taller) -> Unit) {
    val k = LocalColores.current
    val hoy = Fechas.hoy()
    val anteriores = Nucleo.faltaPasar(S, c)              // de días ya cerrados, sin pasar a la reserva
    /* Lo de hoy se suma recién desde 2 horas antes del aviso de la noche: a la mañana todavía es tu plata para gastar en el día. */
    val (hAviso, mAviso) = S.resHora.split(":").map { it.toIntOrNull() ?: 0 }.let { (it.getOrElse(0) { 22 }) to (it.getOrElse(1) { 0 }) }
    val ahora = LocalTime.now()
    val esDeNoche = ahora >= LocalTime.of(hAviso.coerceIn(0, 23), mAviso.coerceIn(0, 59)).minusHours(2) && ahora.hour >= 12
    val conHoy = anteriores + (if (esDeNoche) c.fondo.hoySuma else 0.0)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        /* Para pasar a tu reserva: "Ya lo pasé" se puede tocar también a la noche, antes de que cierre el día */
        if (c.fondo.activo && (conHoy >= 1 || conHoy <= -1)) Tarjeta(Modifier.demo("hoy.reserva").luz("hoy.reserva")) {
            Text("🏦 Para pasar a tu reserva", color = k.suave, fontSize = 15.sp)
            if (conHoy >= 1) {
                Text(dinero(conHoy), fontSize = 32.sp, fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, color = k.verde)
                Text(when {
                    anteriores >= 1 && esDeNoche && c.fondo.hoySuma >= 1 -> "${dinero(anteriores)} de días anteriores + ${dinero(c.fondo.hoySuma)} que te sobran hoy."
                    anteriores >= 1 -> "Es lo que fue al fondo y todavía no pasaste a tu reserva."
                    anteriores <= -1 -> "Ya pasaste una parte de lo de hoy. Te falta esto."
                    else -> "Es lo que te sobra hoy. Pasalo a la noche, cuando ya no vayas a gastar."
                }, fontSize = 14.sp, color = k.suave)
                BotonMP("💙 Abrir Mercado Pago", Modifier.fillMaxWidth(), alAbrirMP)
                Button(onClick = { alYaPase(conHoy) }, Modifier.fillMaxWidth()) { Text("✅ Ya lo pasé") }
                if (anteriores >= 1) OutlinedButton(onClick = { alDejarEnDisponible(anteriores) }, Modifier.fillMaxWidth()) { Text("💙 Lo dejo en disponible de Mercado Pago") }
            } else Text("Pasaste a la reserva ${dinero(-conHoy)} de más (o sacaste del fondo). Retirá esa plata de la reserva para que coincida.",
                fontSize = 14.sp, color = k.naranja)
        }

        if (debo.isNotEmpty()) Box(Modifier.demo("hoy.medeben").luz("hoy.medeben")) { TarjetaMeDeben(debo, alCobrar, alNoPagaron, alDevolviFavor, taller, alGuardarTaller) }

        if (c.fondo.activo) Box(Modifier.demo("hoy.fondo").luz("hoy.fondo")) { TarjetaFondo(S, c, alAbrirFondo) }

        AccesosRapidos(alAnotar, alDictar, alAbrirMP, alPlanes, alIA, alCompartir, alCobrarSeccion)

        TarjetaGastosYEntradas(S, alTocarMovimiento, taller, alAbrirPersona)

        Text("“${fraseDelDia(hoy)}”", fontStyle = FontStyle.Italic, color = k.suave, fontSize = 14.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

/** Sub-vista "Días": la misma lista de la vieja pestaña Días (cada día se abre para ver sus movimientos). */
@Composable
private fun ListaDias(S: Estado, c: Calculo, alTocarMovimiento: (Movimiento) -> Unit, alPosicionHoy: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit) {
    val k = LocalColores.current
    val hoy = Fechas.hoy()
    val dias = Nucleo.diasDelPeriodo(S, hoy, c)
    var abierto by remember { mutableIntStateOf(c.hoyIdx) }
    val corrido = remember(S, hoy) { saldoCorrido(S, hoy) }
    Column(Modifier.demo("dias.lista"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Del ${Fechas.diaYMes(S.start)} al ${Fechas.diaYMes(S.end)} · lo que sobra pasa al día siguiente", fontSize = 13.sp, color = k.suave,
            modifier = Modifier.padding(horizontal = 4.dp))
        dias.forEach { d ->
            val futuro = d.i > c.hoyIdx
            val esHoy = d.i == c.hoyIdx
            Column(Modifier.fillMaxWidth()
                .then(if (esHoy) Modifier.onGloballyPositioned { alPosicionHoy(it) } else Modifier)
                .clip(RoundedCornerShape(18.dp))
                .background(if (esHoy) k.verdeClaro else k.tarjeta)
                .border(1.dp, if (esHoy) k.verde.copy(alpha = 0.35f) else k.linea, RoundedCornerShape(18.dp))
                .clickable { abierto = if (abierto == d.i) -1 else d.i }
                .padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text((if (esHoy) "Hoy · " else "") + d.dia.replaceFirstChar { it.uppercase() } + " " + Fechas.diaYMes(d.iso),
                            fontWeight = FontWeight.SemiBold, color = if (futuro) k.suave else k.texto)
                        val movsDia = S.spent.filter { it.date == d.iso && it.cuentaEnDia }
                        val gastos = movsDia.filter { it.amt > 0 }.sumOf { it.amt }
                        val entradas = -movsDia.filter { it.amt < 0 }.sumOf { it.amt }
                        Text(if (futuro) "Base ${dinero(d.presupuesto)}"
                            else "Tenías ${dinero(d.presupuesto)} · gastaste ${dinero(gastos)}" + (if (entradas > 0) " · entró ${dinero(entradas)}" else ""),
                            fontSize = 13.sp, color = k.suave)
                    }
                    if (!futuro) {
                        Spacer(Modifier.width(8.dp))
                        when {
                            d.sobra < 0 -> Pastilla("Te pasaste ${dinero(-d.sobra)}", false)
                            esHoy -> Pastilla("Te queda ${dinero(d.sobra)}", true)
                            else -> Pastilla("Sobró +${dinero(d.sobra)}", true)
                        }
                    }
                }
                Fechas.feriado(d.iso)?.let { Text("Feriado: ${it.nombre}", fontSize = 12.sp, color = k.suave) }
                if (abierto == d.i) {
                    val movs = S.spent.filter { it.date == d.iso && !it.esMeta }.sortedByDescending { it.id }
                    if (movs.isEmpty()) Text("Sin movimientos", fontSize = 13.sp, color = k.suave, modifier = Modifier.padding(top = 6.dp))
                    movs.forEach { FilaMovimiento(it, corrido[it.id]) { alTocarMovimiento(it) } }
                }
            }
        }
    }
}

fun formatoTasa(t: Double): String = if (t % 1.0 == 0.0) t.toLong().toString() else t.toString().replace('.', ',')

@Composable
fun Mini(titulo: String, valor: String, modifier: Modifier = Modifier, extra: String? = null, colorValor: Color? = null, icono: ImageVector? = null) {
    val k = LocalColores.current
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(k.tarjeta).contorno(20).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icono != null) Box(Modifier.size(30.dp).clip(CircleShape).background(k.verdeClaro), contentAlignment = Alignment.Center) {
            Icon(icono, null, tint = k.verde, modifier = Modifier.size(17.dp)) }
        Text(titulo, fontSize = 12.sp, color = k.suave, maxLines = 1)
        Text(valor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colorValor ?: k.texto, maxLines = 1)
        extra?.let { Text(it, fontSize = 11.sp, color = k.verde, fontWeight = FontWeight.SemiBold, maxLines = 2) }
    }
}

@Composable
fun FilaMovimiento(e: Movimiento, queda: Double? = null, alTocar: () -> Unit) {
    val k = LocalColores.current
    val entrada = e.amt < 0
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = alTocar).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (entrada) k.verdeClaro else k.superficie2), contentAlignment = Alignment.Center) {
            Icon(if (entrada) Icons.Outlined.SouthWest else Icons.Outlined.NorthEast, null, tint = if (entrada) k.verde else k.suave, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(e.note.ifBlank { if (entrada) "Entrada" else (e.cat ?: "Gasto") }, color = k.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            /* cómo se pagó o cobró: efectivo (billetera) o transferencia (Mercado Pago) */
            val ef = com.miplata.reloaded.datos.MEDIO_EFECTIVO
            val pagoEf = e.extra["med"].texto() == ef
            val cobroEf = (e.extra["cobMed"].texto() ?: e.extra["med"].texto()) == ef
            val favor = e.amt < 0 && e.extra["tp"] != null
            val estado = when {
                favor && e.dev == 1 -> "🤝 te lo dio, queda a su favor" + if (pagoEf) " · 💵 en efectivo" else " · 📲 por transferencia"
                favor && e.dev == 2 -> if (e.extra["vuelto"] != null) "🪙 le diste el vuelto" else "✅ ya se usó para pagar lo suyo"
                e.dev == 1 -> "te lo deben"
                e.dev == 2 && e.extra["cobMed"] == null && e.extra["med"] == null -> "✅ me pagó (tocá para decir cómo)"
                e.dev == 2 -> if (cobroEf) "✅ me pagó en efectivo 💵" else "✅ me pagó por transferencia 📲"
                pagoEf -> if (entrada) "💵 entró en efectivo" else "💵 pagado en efectivo"
                else -> null
            }
            val detalle = listOfNotNull(e.cat.takeIf { !entrada }, estado).joinToString(" · ")
            if (detalle.isNotEmpty()) Text(detalle, color = when { favor && e.dev == 1 -> k.verde; e.dev == 1 -> k.naranja; else -> k.suave }, fontSize = 12.sp)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (entrada) "+" + dinero(-e.amt) else dinero(e.amt), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                color = if (entrada) k.verde else k.texto)
            /* Saldo corrido: cuánta plata te quedaba en cuentas después de este movimiento */
            if (queda != null) PastillaQueda(queda)
        }
    }
}
