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
    /** Página de Días: 0 Días · 1 Objetivo (pulso queda por la demo vieja) */
    var pulso by mutableIntStateOf(0)
    var dias by mutableIntStateOf(0)
    /** PLAN: 0 Compromisos · 1 Objetivos · 2 Herramientas */
    var plan by mutableIntStateOf(0)
}

/** Las mini tarjetas de un vistazo: saldo o disponible, Mis cuentas, fondo o días, me deben. */
@Composable
fun TiraMinis(S: Estado, c: Calculo, alAbrirCuentas: () -> Unit, alAbrirFondo: () -> Unit, alMeDeben: () -> Unit) {
    val k = LocalColores.current
    val debo = deudas(S)
    val cc = Nucleo.conciliar(S, c)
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
                ancho.clickable(onClick = alMeDeben),
                extra = if (deben.isEmpty()) "todo al día" else "${deben.size} " + (if (deben.size == 1) "pendiente" else "pendientes"),
                colorValor = if (deben.isEmpty()) k.suave else k.texto, icono = Icons.Outlined.People)
        }

}

/** Sub-vista "Días": la misma lista de la vieja pestaña Días (cada día se abre para ver sus movimientos). */
@Composable
fun ListaDias(S: Estado, c: Calculo, alTocarMovimiento: (Movimiento) -> Unit, alPosicionHoy: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit) {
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

/** Página de la izquierda: tu plata de un vistazo, los días del período y el objetivo por día. */
@Composable
fun PaginaDias(S: Estado, alTocarMovimiento: (Movimiento) -> Unit, alAbrirCuentas: () -> Unit, alAbrirFondo: () -> Unit, alMeDeben: () -> Unit,
               alObjetivo: (Double) -> Unit, alRecalibrar: () -> Unit, alQuitarRecal: () -> Unit) {
    val hoy = Fechas.hoy()
    val c = Nucleo.calcular(S, hoy)
    val scroll = rememberScrollState()
    var contenido by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var tarjetaHoy by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var yaFue by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).onGloballyPositioned { contenido = it }.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TituloPantalla("Tus días")
        TiraMinis(S, c, alAbrirCuentas, alAbrirFondo, alMeDeben)
        SelectorPildora(listOf("Días del período", "Objetivo"), Vistas.dias, { Vistas.dias = it }, clave = "dias")
        if (Vistas.dias == 1) TarjetaObjetivo(S, alObjetivo, alRecalibrar, alQuitarRecal)
        else ListaDias(S, c, alTocarMovimiento) { tarjetaHoy = it }
    }
    /* Al entrar, la lista arranca mostrando el día de hoy */
    LaunchedEffect(tarjetaHoy, Vistas.dias) {
        val col = contenido; val h = tarjetaHoy
        if (!yaFue && Vistas.dias == 0 && col != null && h != null && h.isAttached && col.isAttached) {
            yaFue = true; scroll.scrollTo((col.localPositionOf(h, androidx.compose.ui.geometry.Offset.Zero).y - 200).toInt().coerceAtLeast(0))
        }
    }
}
