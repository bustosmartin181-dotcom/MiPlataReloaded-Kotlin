package com.miplata.reloaded.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miplata.reloaded.R
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/* Colores de Mi Plata Reloaded: un solo diseño fintech limpio. "verde" es el color principal
   (el nombre quedó de la primera versión): con otra paleta puede ser azul, violeta, etc. */
data class Colores(
    val fondo: Color, val tarjeta: Color, val texto: Color, val suave: Color, val linea: Color,
    val verde: Color, val sobreVerde: Color, val verdeClaro: Color, val naranja: Color, val rojo: Color,
    val argentina: Boolean = false, val oscuro: Boolean = false,
    /** Superficie secundaria: fondo de las píldoras, mini tarjetas y campos */
    val superficie2: Color = tarjeta,
) {
    /** Nombres del sistema nuevo (mismo color que "verde"/"verdeClaro") */
    val acento get() = verde
    val acentoClaro get() = verdeClaro
}

/** Un color de tema: [principal claro, principal oscuro, suave claro, suave oscuro]. */
data class Paleta(val nombre: String, val claro: Color, val oscuro: Color, val suaveClaro: Color, val suaveOscuro: Color)

val PALETAS = linkedMapOf(
    "esmeralda" to Paleta("Esmeralda", Color(0xFF00A368), Color(0xFF2EE6A0), Color(0xFFE3F8EF), Color(0xFF0E2E23)),
    "zafiro" to Paleta("Zafiro", Color(0xFF2563EB), Color(0xFF7AA7FF), Color(0xFFE3ECFD), Color(0xFF14254A)),
    "violeta" to Paleta("Violeta", Color(0xFF7C3AED), Color(0xFFB794F6), Color(0xFFEFE7FD), Color(0xFF2A1C4A)),
    "ambar" to Paleta("Ámbar", Color(0xFFC2620A), Color(0xFFFBA54F), Color(0xFFFCEEDD), Color(0xFF3E240C)),
    "coral" to Paleta("Coral", Color(0xFFDC3F33), Color(0xFFFF8A7F), Color(0xFFFDE6E3), Color(0xFF461A16)),
    "rosa" to Paleta("Rosa", Color(0xFFC0307A), Color(0xFFF58AB8), Color(0xFFFCE4EF), Color(0xFF461A30)),
    "grafito" to Paleta("Grafito", Color(0xFF334155), Color(0xFFCBD5E1), Color(0xFFE7EBF0), Color(0xFF232A35)),
    "argentina" to Paleta("Argentina", Color(0xFF2C77B8), Color(0xFF7DBDEB), Color(0xFFDCEBF8), Color(0xFF173A5C)),
)

/** Las claves de color de la app original siguen andando (la copia .json es compatible en los dos sentidos). */
fun claveColor(c: String): String = when (c) {
    "verde" -> "esmeralda"; "azul" -> "zafiro"; "naranja" -> "ambar"; "rojo" -> "coral"
    else -> if (c in PALETAS) c else "esmeralda"
}

fun colores(color: String, oscuro: Boolean): Colores {
    val clave = claveColor(color)
    val p = PALETAS[clave]!!
    val arg = clave == "argentina"
    return if (!oscuro) Colores(
        fondo = if (arg) Color(0xFFF3F7FB) else Color(0xFFF6F8FB), tarjeta = Color.White,
        texto = Color(0xFF0F172A), suave = Color(0xFF64748B), linea = Color(0xFFE5E9F0),
        verde = p.claro, sobreVerde = Color.White, verdeClaro = p.suaveClaro,
        naranja = Color(0xFFB4670E), rojo = Color(0xFFC62828), argentina = arg, superficie2 = Color(0xFFEEF2F6))
    else Colores(
        fondo = if (arg) Color(0xFF0A1520) else Color(0xFF0A0C10), tarjeta = if (arg) Color(0xFF142536) else Color(0xFF151922),
        texto = Color(0xFFF1F3F7), suave = Color(0xFF9CA3AF), linea = Color(0xFF262D3A),
        verde = p.oscuro, sobreVerde = Color(0xFF07130E), verdeClaro = p.suaveOscuro,
        naranja = Color(0xFFF0A54A), rojo = Color(0xFFFF6B6B), argentina = arg, oscuro = true, superficie2 = Color(0xFF1E2430))
}

val LocalColores = staticCompositionLocalOf { colores("esmeralda", false) }

/** Plus Jakarta Sans: la letra de toda la app. Viene adentro del APK (anda sin internet). */
val Jakarta = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
)
val PlusJakartaSans = Jakarta

/** La letra de los montos grandes (antes con serifa): ahora también Plus Jakarta Sans. */
val Serif: FontFamily get() = Jakarta

/** Toda la letra de la app en Plus Jakarta Sans, con números del mismo ancho (los montos no "bailan"). */
private fun tipografia(): Typography {
    val t = Typography()
    fun TextStyle.j() = copy(fontFamily = Jakarta, fontFeatureSettings = "tnum")
    return Typography(
        displayLarge = t.displayLarge.j(), displayMedium = t.displayMedium.j(), displaySmall = t.displaySmall.j(),
        headlineLarge = t.headlineLarge.j(), headlineMedium = t.headlineMedium.j(), headlineSmall = t.headlineSmall.j(),
        titleLarge = t.titleLarge.j(), titleMedium = t.titleMedium.j(), titleSmall = t.titleSmall.j(),
        bodyLarge = t.bodyLarge.j(), bodyMedium = t.bodyMedium.j(), bodySmall = t.bodySmall.j(),
        labelLarge = t.labelLarge.j(), labelMedium = t.labelMedium.j(), labelSmall = t.labelSmall.j(),
    )
}

/** tema: "auto", "claro" u "oscuro". color: una clave de PALETAS (o la vieja de la app original). */
@Composable
fun TemaMiPlata(color: String = "esmeralda", tema: String = "auto", contenido: @Composable () -> Unit) {
    val oscuro = when (tema) { "oscuro" -> true; "claro" -> false; else -> isSystemInDarkTheme() }
    val c = colores(color, oscuro)
    val esquema = if (oscuro)
        darkColorScheme(primary = c.verde, onPrimary = c.sobreVerde, background = c.fondo, surface = c.tarjeta, onSurface = c.texto,
            surfaceContainerLow = c.tarjeta, surfaceContainerHigh = c.tarjeta, surfaceContainerHighest = c.superficie2, secondaryContainer = c.verdeClaro,
            onSecondaryContainer = c.verde, onSurfaceVariant = c.suave, outline = c.suave, outlineVariant = c.linea)
    else lightColorScheme(primary = c.verde, onPrimary = c.sobreVerde, background = c.fondo, surface = c.tarjeta, onSurface = c.texto,
            surfaceContainerLow = c.tarjeta, surfaceContainerHigh = c.tarjeta, surfaceContainerHighest = c.superficie2, secondaryContainer = c.verdeClaro,
            onSecondaryContainer = c.verde, onSurfaceVariant = c.suave, outline = c.suave, outlineVariant = c.linea)
    val formas = Shapes(extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
    CompositionLocalProvider(LocalColores provides c) { MaterialTheme(colorScheme = esquema, typography = tipografia(), shapes = formas, content = contenido) }
}

/** Fondo del tema Argentina: franjas celeste, blanca y celeste, con el Sol de Mayo, bien suaves. */
@Composable
fun FondoArgentina() {
    val k = LocalColores.current
    if (!k.argentina) return
    val celeste = if (k.oscuro) Color(0xFF1C3E5E) else Color(0xFFCFE4F6)
    val sol = Color(0xFFF6B40E).copy(alpha = if (k.oscuro) 0.22f else 0.30f)
    Canvas(Modifier.fillMaxSize()) {
        val franja = size.height / 3
        drawRect(celeste, Offset.Zero, Size(size.width, franja))
        drawRect(celeste, Offset(0f, franja * 2), Size(size.width, franja))
        val centro = Offset(size.width / 2, size.height / 2)
        val r = minOf(size.width, franja) * 0.16f
        for (i in 0 until 32) rotate(i * 360f / 32, centro) {
            val largo = if (i % 2 == 0) r * 1.9f else r * 1.55f
            drawLine(sol, Offset(centro.x, centro.y - r * 1.05f), Offset(centro.x, centro.y - largo), strokeWidth = if (i % 2 == 0) r * 0.16f else r * 0.09f)
        }
        drawCircle(sol, r, centro)
    }
}

private val simbolos = DecimalFormatSymbols(Locale("es", "AR")).apply { groupingSeparator = '.'; decimalSeparator = ',' }
private val sinCentavos = DecimalFormat("#,##0", simbolos)
private val conCentavos = DecimalFormat("#,##0.00", simbolos)

/** $20.859 (redondeado, como la app original). */
fun pesos(n: Double): String = (if (n.roundToLong() < 0) "-" else "") + "$" + sinCentavos.format(abs(n.roundToLong()))
/** $20.859,07 */
fun pesosCentavos(n: Double): String = (if (n < 0) "-" else "") + "$" + conCentavos.format(abs(n))

/** Lee un monto escrito a mano: "3.500,50" -> 3500.5 (igual que la app original). */
fun aNumero(t: String): Double =
    t.replace(".", "").replace(",", ".").filter { it.isDigit() || it == '.' || it == '-' }.toDoubleOrNull() ?: 0.0
