package com.miplata.reloaded.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Las 3 pestañas de Mi Plata Reloaded. */
enum class Destino(val titulo: String, val icono: ImageVector) {
    PULSO("Pulso", Icons.Outlined.Home), PLAN("Plan", Icons.Outlined.ListAlt), MAS("Más", Icons.Outlined.MoreHoriz)
}

/** Barra de abajo flotante con forma de píldora: Pulso · Plan · [+] · Más · 🎤
 *  El + del centro anota un gasto; el micrófono lo dicta. */
@Composable
fun BarraNavegacion(destino: Destino, alCambiar: (Destino) -> Unit, alAnotar: () -> Unit, alDictar: () -> Unit) {
    val k = LocalColores.current
    val forma = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth()
            .shadow(14.dp, forma, clip = false, ambientColor = Color(0x330F172A), spotColor = Color(0x400F172A))
            .clip(forma).background(k.tarjeta).border(1.dp, k.linea, forma)
            .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Item(Destino.PULSO, destino, alCambiar)
            Item(Destino.PLAN, destino, alCambiar)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(54.dp).demo("fab", alAnotar).demo("an.abrir", alAnotar)
                    .shadow(6.dp, CircleShape, clip = false, ambientColor = k.verde, spotColor = k.verde)
                    .clip(CircleShape).background(k.verde).clickable(onClick = alAnotar),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, "Anotar gasto", tint = k.sobreVerde, modifier = Modifier.size(28.dp))
                }
            }
            Item(Destino.MAS, destino, alCambiar)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(44.dp).demo("an.dictar", alDictar).clip(CircleShape).background(k.verdeClaro).clickable(onClick = alDictar),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Mic, "Dictar gasto", tint = k.verde, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun RowScope.Item(d: Destino, actual: Destino, alCambiar: (Destino) -> Unit) {
    val k = LocalColores.current
    val elegido = d == actual
    val fondo by androidx.compose.animation.animateColorAsState(if (elegido) k.verdeClaro else Color.Transparent, label = "nav")
    Column(Modifier.weight(1f).demo("nav.${d.name}", accion = { alCambiar(d) })
        .clip(RoundedCornerShape(24.dp)).clickable { alCambiar(d) }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(Modifier.width(48.dp).height(28.dp).background(fondo, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
            Icon(d.icono, d.titulo, tint = if (elegido) k.verde else k.suave, modifier = Modifier.size(22.dp))
        }
        Text(d.titulo, fontSize = 11.sp, color = if (elegido) k.verde else k.suave, fontWeight = if (elegido) FontWeight.Bold else FontWeight.Medium)
    }
}
