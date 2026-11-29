package com.miplata.reloaded.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Accesos rápidos: una tira de botones redondos (Anotar, Dictar, Mercado Pago, Planes, IA, Compartir, Cobrar). */
@Composable
fun AccesosRapidos(alAnotar: () -> Unit, alDictar: () -> Unit, alMP: () -> Unit, alPlanes: () -> Unit, alIA: () -> Unit, alCompartir: () -> Unit,
                   alCobrar: () -> Unit = {}) {
    val k = LocalColores.current
    Tarjeta {
        Titulo("Accesos rápidos")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Atajo("Anotar", Icons.Outlined.Add, k.verde, k.sobreVerde, alAnotar)
            Atajo("Dictar", Icons.Outlined.Mic, k.verdeClaro, k.verde, alDictar)
            Atajo("Mercado\nPago", Icons.Outlined.AccountBalanceWallet, Color(0xFF009EE3), Color.White, alMP)
            Atajo("Cobrar", Icons.Outlined.Paid, Color(0xFF25D366), Color.White, alCobrar)
            Atajo("Mis\nplanes", Icons.Outlined.Flag, k.verdeClaro, k.verde, alPlanes)
            Atajo("Preguntale\na tu plata", Icons.Outlined.AutoAwesome, k.verdeClaro, k.verde, alIA)
            Atajo("Compartir\nresumen", Icons.Outlined.Share, k.verdeClaro, k.verde, alCompartir)
        }
    }
}

@Composable
private fun Atajo(texto: String, icono: ImageVector, fondo: Color, tinta: Color, alTocar: () -> Unit) {
    val k = LocalColores.current
    Column(Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = alTocar).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
            Icon(icono, texto.replace("\n", " "), tint = tinta, modifier = Modifier.size(24.dp))
        }
        Text(texto, Modifier.padding(top = 6.dp), fontSize = 11.sp, color = k.texto, textAlign = TextAlign.Center, lineHeight = 13.sp)
    }
}
