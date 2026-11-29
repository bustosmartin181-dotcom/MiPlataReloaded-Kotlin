package com.miplata.reloaded.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** El título grande de cada pantalla ("Plan del período", "Más"…). */
@Composable
fun TituloPantalla(t: String, modifier: Modifier = Modifier) = Text(t, modifier, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
    color = LocalColores.current.texto, letterSpacing = (-0.6).sp, lineHeight = 34.sp)

/** Contorno finito y neutro (reemplaza a la vieja "línea de color" de los bloques). */
@Composable
fun Modifier.contorno(radio: Int = 20): Modifier = this.border(1.dp, LocalColores.current.linea, RoundedCornerShape(radio.dp))

/** Tarjeta base del diseño único: blanca, borde finito, sombra apenas en claro y radio de 22. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    color: Color = LocalColores.current.tarjeta,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val k = LocalColores.current
    val forma = RoundedCornerShape(22.dp)
    Column(modifier.fillMaxWidth()
        .then(if (k.oscuro) Modifier else Modifier.shadow(1.5.dp, forma, clip = false, ambientColor = Color(0x140F172A), spotColor = Color(0x1A0F172A)))
        .clip(forma).background(color)
        .border(1.dp, k.linea, forma)
        .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = contenido)
}

/** Selector tipo píldora (segmented control): reemplaza a los bloques reordenables.
 *  [clave] sirve para que la demo automática toque cada opción ("pildora.<clave>.<opción>"). */
@Composable
fun SelectorPildora(opciones: List<String>, seleccionado: Int, alSeleccionar: (Int) -> Unit, modifier: Modifier = Modifier, clave: String? = null) {
    val k = LocalColores.current
    Row(modifier.fillMaxWidth().background(k.superficie2, RoundedCornerShape(50)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        opciones.forEachIndexed { i, t ->
            val elegido = i == seleccionado
            val fondo by androidx.compose.animation.animateColorAsState(if (elegido) k.tarjeta else Color.Transparent, label = "pildora")
            Box(Modifier.weight(1f)
                .then(if (clave != null) Modifier.demo("pildora.$clave.$t", accion = { alSeleccionar(i) }) else Modifier)
                .then(if (elegido && !k.oscuro) Modifier.shadow(1.dp, RoundedCornerShape(50), clip = false) else Modifier)
                .clip(RoundedCornerShape(50)).background(fondo)
                .clickable { alSeleccionar(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center) {
                Text(t, fontSize = 14.sp, maxLines = 1, fontWeight = if (elegido) FontWeight.Bold else FontWeight.Medium,
                    color = if (elegido) k.texto else k.suave)
            }
        }
    }
}

/** Encabezado chiquito de un grupo de tarjetas (en Más). */
@Composable
fun Seccion(t: String) = Text(t.uppercase(), Modifier.padding(start = 6.dp, top = 6.dp), fontSize = 12.sp,
    fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = LocalColores.current.suave)

/** Barra horizontal partida en colores, para ver en qué se va la plata del período. */
@Composable
fun BarraDistribucion(partes: List<Pair<Double, Color>>, modifier: Modifier = Modifier) {
    val k = LocalColores.current
    val total = partes.sumOf { kotlin.math.max(0.0, it.first) }
    Row(modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(k.superficie2),
        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (total > 0) partes.filter { it.first > 0 }.forEach { (v, c) ->
            Box(Modifier.weight((v / total).toFloat().coerceAtLeast(0.001f)).fillMaxHeight().background(c))
        }
    }
}

@Composable
fun Renglon(izq: String, der: String, colorDer: Color = LocalColores.current.texto, negrita: Boolean = true) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(izq, color = LocalColores.current.suave, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(der, color = colorDer, fontSize = 15.sp, fontWeight = if (negrita) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
fun Titulo(t: String) = Text(
    t, fontSize = 18.sp, fontWeight = FontWeight.Bold,
    color = LocalColores.current.texto, lineHeight = 24.sp, letterSpacing = (-0.3).sp
)

@Composable
fun Subtitulo(t: String) = Text(
    t, fontSize = 13.sp, lineHeight = 19.sp,
    color = LocalColores.current.suave
)


/** Pastillita de color: verde si te queda / sobró, roja si te pasaste (Días y saldo corrido). */
@Composable
fun Pastilla(texto: String, bien: Boolean, modifier: Modifier = Modifier) {
    val k = LocalColores.current
    val color = if (bien) k.verde else k.rojo
    Text(texto, modifier.background(if (bien) k.verdeClaro else k.rojo.copy(alpha = if (k.oscuro) 0.20f else 0.12f), RoundedCornerShape(50))
        .padding(horizontal = 10.dp, vertical = 3.dp),
        color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
}

/** Saldo corrido: después de cada gasto (o entrada), cuánta plata te quedaba EN CUENTAS (Mis cuentas, en general),
 *  no solo la del día. Arranca en el saldo de hoy y va para atrás deshaciendo cada movimiento, como un resumen del banco.
 *  Devuelve id del movimiento -> saldo después. Vacío si no cargaste Mis cuentas. */
fun saldoCorrido(S: com.miplata.reloaded.nucleo.Estado, hoy: String): Map<Long, Double> {
    val c = com.miplata.reloaded.nucleo.Nucleo.calcular(S, hoy)
    val cc = com.miplata.reloaded.nucleo.Nucleo.conciliar(S, c)
    if (!cc.hayCuentas) return emptyMap()
    val salida = HashMap<Long, Double>()
    var saldo = cc.total
    S.spent.filter { !it.esMeta }.sortedWith(compareByDescending<com.miplata.reloaded.nucleo.Movimiento> { it.date }.thenByDescending { it.id })
        .forEach { m ->
            salida[m.id] = saldo
            /* lo que movió las cuentas: un gasto bajó el saldo, una entrada lo subió; si ya te lo devolvieron, se anuló */
            val efecto = -m.amt + (if (m.dev == 2) m.amt else 0.0)
            saldo -= efecto
        }
    return salida
}

/** El texto de la pastilla del saldo corrido */
@Composable
fun PastillaQueda(queda: Double) =
    if (queda >= 0) Pastilla("Te quedan ${dinero(queda)}", true) else Pastilla("Te pasaste ${dinero(-queda)}", false)
