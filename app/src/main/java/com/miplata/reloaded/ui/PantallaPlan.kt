package com.miplata.reloaded.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miplata.reloaded.datos.Almacen
import com.miplata.reloaded.nucleo.*

private sealed interface HojaPlan {
    data class Gasto(val k: Int, val nuevo: Boolean) : HojaPlan
    data object Ingresos : HojaPlan
    data object Proximos : HojaPlan
    data object Actual : HojaPlan
    data object Nuevo : HojaPlan
    data class UnaMeta(val m: Meta?) : HojaPlan
    data class UnPlan(val p: Plan?) : HojaPlan
    data class Detalle(val k: Int) : HojaPlan
    data class IPC(val k: Int) : HojaPlan
    data object Vacas : HojaPlan
    data object Agui : HojaPlan
}

@Composable
fun PantallaPlan(S: Estado, almacen: Almacen, alCambiar: () -> Unit, aviso: (String) -> Unit, alPagarMP: (Int) -> Unit = {}, abrirPeriodoNuevo: Boolean = false, alAbrirPeriodo: () -> Unit = {},
                 alAbrirFondo: () -> Unit = {}, alAbrirTaller: () -> Unit = {}) {
    val k = LocalColores.current
    val c = Nucleo.calcular(S, Fechas.hoy())
    var hoja by remember { mutableStateOf<HojaPlan?>(if (abrirPeriodoNuevo) HojaPlan.Nuevo else null) }
    var pagandoPlan by remember { mutableStateOf<Plan?>(null) }   // ✅ Pagado: ¿con qué lo pagaste?
    var pagandoGasto by remember { mutableStateOf<Int?>(null) }   // lo mismo, para un gasto importante
    LaunchedEffect(abrirPeriodoNuevo) { if (abrirPeriodoNuevo) { hoja = HojaPlan.Nuevo; alAbrirPeriodo() } }

    fun avisoPago(medio: String?, monto: Double) = aviso(when (medio) {
        null -> "Marcado como pagado ✅ (sin tocar tus cuentas)"
        com.miplata.reloaded.datos.MEDIO_EFECTIVO -> "Pagado ✅ · bajaron ${dinero(monto)} de tu Efectivo"
        else -> "Pagado ✅ · bajaron ${dinero(monto)} de Mercado Pago" })
    fun avisoPendiente(med: String?, monto: Double) = aviso("Marcado como pendiente" +
        (if (med != null) ": ${dinero(monto)} volvieron a ${if (med == com.miplata.reloaded.datos.MEDIO_EFECTIVO) "Efectivo" else "Mercado Pago"}" else ""))
    pagandoPlan?.let { p ->
        DialogoConQuePagaste(p.n.ifBlank { "el plan" }, p.cuota, alCerrar = { pagandoPlan = null }) { medio, monto ->
            pagandoPlan = null; almacen.marcarPlanPagado(p.id, true, medio, monto); alCambiar(); avisoPago(medio, monto)
        }
    }
    pagandoGasto?.let { i ->
        val it = S.items.getOrNull(i)
        if (it == null) LaunchedEffect(i) { pagandoGasto = null }
        else DialogoConQuePagaste(it.n, it.a, alCerrar = { pagandoGasto = null }) { medio, monto ->
            pagandoGasto = null; almacen.marcarPagado(i, true, medio, monto); alCambiar(); avisoPago(medio, monto)
        }
    }
    /** Tocar Pagado/Pendiente en un gasto importante: pagado → ventanita; pendiente → la plata vuelve. */
    fun tocarPagadoGasto(i: Int, v: Boolean) {
        if (v) { pagandoGasto = i; return }
        val it = S.items.getOrNull(i) ?: return
        val med = it.extra["pMed"].texto(); val monto = it.extra["pMonto"].num()
        almacen.marcarPagado(i, false); alCambiar(); avisoPendiente(med, monto)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 10.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TituloPantalla("Plan del período")
                Text("Del ${Fechas.diaYMes(S.start)} al ${Fechas.diaYMes(S.end)}", fontSize = 14.sp, color = k.suave)
            }
            FilledTonalButton(onClick = { hoja = HojaPlan.Nuevo }) { Text("Período nuevo") }
        }

        /* ---------- Resumen del período (siempre a la vista) ---------- */
        val enPlanes = S.planes.filter { it.activo && !it.fin }.sumOf { it.cuota }
        val diaADia = S.sueldo + S.previo - c.total - enPlanes
        Tarjeta(Modifier.clickable { hoja = HojaPlan.Actual }) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Para el día a día", fontSize = 13.sp, color = k.suave)
                    Text(dinero(diaADia), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = k.texto, letterSpacing = (-0.5).sp)
                }
                Text("de ${dinero(S.sueldo + S.previo)}", fontSize = 13.sp, color = k.suave)
            }
            BarraDistribucion(listOf(c.total - c.porPagar to k.suave, c.porPagar to k.naranja, enPlanes to k.verde.copy(alpha = 0.5f), diaADia to k.verde))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Leyenda(k.suave, "Pagado"); Leyenda(k.naranja, "Falta pagar"); if (enPlanes > 0) Leyenda(k.verde.copy(alpha = 0.5f), "Planes"); Leyenda(k.verde, "Día a día")
            }
            HorizontalDivider(color = k.linea)
            Renglon("Ingresos", dinero(S.sueldo))
            if (S.previo != 0.0) Renglon("Saldo previo", dinero(S.previo))
            Renglon("Gastos importantes", dinero(c.total))
            Renglon("Falta pagar", dinero(c.porPagar), colorDer = if (c.porPagar > 0) k.naranja else k.verde)
            if (enPlanes > 0) Renglon("Mis planes activos", dinero(enPlanes))
            Text("Tocá para cambiar fechas o saldo previo", fontSize = 12.sp, color = k.suave)
        }

        /* ---------- Compromisos · Objetivos · Herramientas ---------- */
        SelectorPildora(listOf("Compromisos", "Objetivos", "Herramientas"), Vistas.plan, { Vistas.plan = it }, clave = "plan")

        when (Vistas.plan) {
            1 -> {
                TarjetaMetas(S) { hoja = HojaPlan.UnaMeta(it) }
                TarjetaPlanes(S, c, alAgregar = { hoja = HojaPlan.UnPlan(null) }, alEditar = { hoja = HojaPlan.UnPlan(it) },
                    alActivar = { p, on -> almacen.activarPlan(p.id, on); alCambiar()
                        aviso(if (on) "Activado: se descuentan ${dinero(p.cuota)} de este período" else "Desactivado: la plata vuelve a tu disponible") },
                    alPagado = { p, v ->
                        if (v) pagandoPlan = p
                        else { almacen.marcarPlanPagado(p.id, false); alCambiar(); avisoPendiente(p.pMed, p.pMonto) } })
                if (c.fondo.activo) TarjetaFondo(S, c, alAbrirFondo)
                else Tarjeta {
                    Titulo("Fondo de ahorro")
                    Subtitulo("Lo que no gastás cada día se puede guardar en un fondo aparte. Se activa en Más → Tu plata.")
                }
            }
            2 -> {
                if (Aguinaldo.seMuestra(S.crudo, Fechas.hoy())) TarjetaAguinaldo(S) { hoja = HojaPlan.Agui }
                TarjetaVacaciones(S) { hoja = HojaPlan.Vacas }
                Tarjeta(Modifier.clickable(onClick = alAbrirTaller)) {
                    Titulo("🔧 Compras del taller")
                    Subtitulo("Los muchachos, los precios y tu horario. A la hora del desayuno o la merienda la app se pone en modo Taller sola.")
                    Button(onClick = alAbrirTaller, Modifier.fillMaxWidth()) { Text("Abrir Compras del taller") }
                }
            }
            else -> {
                Tarjeta(Modifier.clickable { hoja = HojaPlan.Ingresos }) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Titulo("Ingresos"); Spacer(Modifier.weight(1f)); Text("Editar", color = k.verde, fontWeight = FontWeight.SemiBold) }
                    S.ingresos.forEach { Renglon(it.cat, dinero(it.a), negrita = false) }
                    if (S.ingresos.size > 1) Renglon("Total", dinero(S.sueldo))
                }
                Box(Modifier.demo("plan.pagar").luz("plan.pagar")) { TarjetaPagarAlCobrar(S,
                    alPagado = { i, v -> tocarPagadoGasto(i, v) },
                    alDetalles = { i -> hoja = HojaPlan.Detalle(i) },
                    alAgregar = { val n = almacen.agregarItem(); alCambiar(); hoja = HojaPlan.Gasto(n, true) },
                    alPagarMP = alPagarMP, alIPC = { i -> hoja = HojaPlan.IPC(i) }) }
                TarjetaCuotas(S)
                Tarjeta(Modifier.clickable { hoja = HojaPlan.Proximos }) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Titulo("Para el próximo período"); Spacer(Modifier.weight(1f)); Text("Editar", color = k.verde, fontWeight = FontWeight.SemiBold) }
                    if (S.proximos.isEmpty()) Subtitulo("Anotá gastos que ya sabés que vas a tener cuando cobres.")
                    S.proximos.forEach { Renglon(it.n.ifBlank { "Sin nombre" }, dinero(it.a), negrita = false) }
                    S.items.filter { it.f != false && it.extra["prox"] != null }.forEach {
                        Renglon(it.n + " (próximo)", dinero(it.extra["prox"].num()), negrita = false)
                    }
                }
                Tarjeta {
                    Titulo("¿Cobraste?")
                    Subtitulo("Cuando cobres, empezá el período nuevo. El actual termina el ${Fechas.diaYMes(S.end)}.")
                    Button(onClick = { hoja = HojaPlan.Nuevo }, Modifier.fillMaxWidth()) { Text("Empezar período nuevo") }
                }
            }
        }
    }

    when (val h = hoja) {
        is HojaPlan.Gasto -> S.items.getOrNull(h.k)?.let { item ->
            HojaGasto(item, h.nuevo,
                alCerrar = {
                    if (h.nuevo && item.n.isBlank() && item.a == 0.0) { almacen.quitarItem(h.k); alCambiar() }
                    hoja = null
                },
                alGuardar = { _, monto, campos ->
                    almacen.cambiarItem(h.k, campos)
                    if (monto != item.a) almacen.cambiarMontoItem(h.k, monto)
                    alCambiar(); hoja = null; aviso("Guardado")
                },
                alQuitar = { almacen.quitarItem(h.k); alCambiar(); hoja = null; aviso("Gasto quitado") })
        }
        HojaPlan.Ingresos -> HojaIngresos(S.ingresos, { hoja = null }) { almacen.guardarIngresos(it); alCambiar(); hoja = null; aviso("Ingresos guardados") }
        HojaPlan.Proximos -> HojaProximos(S.proximos, { hoja = null }) { almacen.guardarProximos(it); alCambiar(); hoja = null; aviso("Guardado") }
        HojaPlan.Actual -> HojaPeriodoActual(S, { hoja = null }) { ini, fin, previo ->
            almacen.cambiarTodo { o -> kotlinx.serialization.json.JsonObject(o + mapOf("start" to kotlinx.serialization.json.JsonPrimitive(ini),
                "end" to kotlinx.serialization.json.JsonPrimitive(fin), "previo" to num(previo))) }
            alCambiar(); hoja = null; aviso("Período actualizado")
        }
        HojaPlan.Nuevo -> HojaPeriodoNuevo(S, c, { hoja = null }) { previo, ini, fin ->
            val terminadas = almacen.periodoNuevo(previo, ini, fin)
            alCambiar(); hoja = null
            aviso(if (terminadas.isEmpty()) "¡Período nuevo! Revisá tus gastos importantes." else "Período nuevo. Terminaste de pagar: " + terminadas.joinToString(", "))
        }
        is HojaPlan.Detalle -> S.items.getOrNull(h.k)?.let { item ->
            val ctx = androidx.compose.ui.platform.LocalContext.current
            HojaDetalleGasto(item, { hoja = null },
                alPagarMP = { hoja = null; alPagarMP(h.k) },
                alPagado = { v -> hoja = null; tocarPagadoGasto(h.k, v) },
                alEditar = { hoja = HojaPlan.Gasto(h.k, false) },
                alCopiar = { titulo, valor -> MercadoPago.copiar(ctx, titulo, valor); aviso("Copiado: $valor") })
        }
        is HojaPlan.IPC -> S.items.getOrNull(h.k)?.let { item ->
            HojaIPC(item, { hoja = null }) { cada, factor ->
                almacen.cambiarTodo { Ipc.aplicar(it, h.k, cada, factor) }; alCambiar(); hoja = null
                aviso("Nuevo: ${dinero(cada)}" + (if ((Ipc.de(item)?.partes ?: 1) > 1) " cada uno" else "") + " desde ${mesYAnio(Ipc.de(item)!!.prox)}")
            }
        }
        is HojaPlan.UnaMeta -> HojaMeta(S, h.m, { hoja = null },
            alGuardar = { n, t, g0, f -> almacen.guardarMeta(h.m?.id, n, t, g0, f); alCambiar(); hoja = null; aviso("Meta guardada") },
            alAportar = { monto -> h.m?.let { almacen.aportar(it.id, it.n, monto) }; alCambiar(); hoja = null; aviso("Apartaste ${dinero(monto)}") },
            alQuitar = { h.m?.let { almacen.quitarMeta(it.id) }; alCambiar(); hoja = null; aviso("Meta borrada") })
        is HojaPlan.UnPlan -> HojaPlanEditar(h.p, { hoja = null },
            alGuardar = { n, t, m -> almacen.guardarPlan(h.p?.id, n, t, m); alCambiar(); hoja = null; aviso("Plan guardado") },
            alBorrar = { h.p?.let { almacen.borrarPlan(it.id) }; alCambiar(); hoja = null; aviso("Plan borrado") })
        HojaPlan.Vacas -> HojaVacaciones(S, { hoja = null },
            alGuardar = { almacen.guardarVacaciones(it); alCambiar(); hoja = null; aviso("Simulación guardada 🏖️") },
            alCargar = { almacen.cargarVacaciones(it); alCambiar(); hoja = null
                aviso("Vacaciones cargadas: ${dinero(it.total)}" + if (it.aparte) " · tu día no cambia" else " · se reparten en los días que quedan") })
        HojaPlan.Agui -> HojaAguinaldo(S, { hoja = null },
            alGuardar = { t, p -> almacen.guardarAguinaldo(t, p); alCambiar(); aviso("Aguinaldo guardado 💰") },
            alUsar = { parte, n, m, como -> almacen.usarAguinaldo(parte, n, m, como); alCambiar()
                aviso("Usaste ${dinero(m)} de $parte" + if (como == "gasto") " · tu día no cambia" else " · se reparte en tus días") },
            alDeshacer = { almacen.deshacerUsoAguinaldo(it); alCambiar(); aviso("Deshecho: la plata volvió a su parte") })
        null -> {}
    }
}

@Composable
private fun Leyenda(color: androidx.compose.ui.graphics.Color, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, androidx.compose.foundation.shape.CircleShape))
        Text(" $t", fontSize = 11.sp, color = LocalColores.current.suave)
    }
}
