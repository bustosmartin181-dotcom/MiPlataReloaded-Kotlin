package com.miplata.reloaded.ui

import java.text.Normalizer

/** Lo que entendió la charla de un mensaje (escrito o dictado). Todo se entiende en el teléfono, sin internet. */
sealed interface Intencion {
    data class Gasto(val monto: Double, val nota: String, val categoria: String?, val efectivo: Boolean) : Intencion
    data class Entrada(val monto: Double, val nota: String, val efectivo: Boolean) : Intencion
    data class MeDeben(val monto: Double, val nota: String) : Intencion
    data object Queda : Intencion
    data object Manana : Intencion
    data class Ir(val adonde: Lugar) : Intencion
    data class Tema(val tema: String) : Intencion
    data object Deshacer : Intencion
    data object Ayuda : Intencion
    /** No es un gasto ni una pregunta conocida: va a Gemini (si hay clave) */
    data class Otra(val texto: String) : Intencion
}

enum class Lugar { PLAN, DIAS, OBJETIVO, MAS, FONDO, CUENTAS, RESUMEN, TALLER, MEDEBEN, MOVIMIENTOS, IA, PERIODO }

object Charla {
    /** sin tildes y en minúscula, para comparar fácil */
    fun normal(t: String): String =
        Normalizer.normalize(t.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace(Regex("[¿?¡!]"), " ").trim()

    private fun hay(t: String, vararg palabras: String) = palabras.any { Regex("\\b$it").containsMatchIn(t) }

    private val VERBOS_GASTO = Regex("""\b(gaste|gasto|pague|pago|compre|compro|saque|puse|cargue|me gaste|me salio|salio)\b""")
    private val VERBOS_ENTRADA = Regex("""\b(me entr\w*|entr(o|aron)|cobre|me pag\w*|me transfir\w*|me deposit\w*|ingres\w*|gane|me dieron|recibi|me devolvi\w*|me mand\w*)\b""")
    private val VERBOS_DEBEN = Regex("""\b(me deben|me debe|le preste|les preste|preste|me tiene que|me tienen que|fiado|le fie)\b""")

    fun entender(texto: String): Intencion {
        val t = normal(texto)
        if (t.isBlank()) return Intencion.Ayuda
        if (hay(t, "deshac", "borra lo ultimo", "borrar lo ultimo", "borra el ultimo", "me equivoque")) return Intencion.Deshacer
        if (hay(t, "modo oscuro", "tema oscuro", "ponelo oscuro", "pone oscuro")) return Intencion.Tema("oscuro")
        if (hay(t, "modo claro", "tema claro", "ponelo claro", "pone claro")) return Intencion.Tema("claro")
        if (hay(t, "modo automatico", "tema automatico")) return Intencion.Tema("auto")

        val (montoTxt, detalle) = interpretarDictado(texto)
        val monto = aNumero(montoTxt)
        val efectivo = hay(t, "efectivo", "en mano", "billete", "cash")
        if (monto > 0) {
            val nota = limpiarNota(detalle)
            return when {
                VERBOS_DEBEN.containsMatchIn(t) -> Intencion.MeDeben(monto, nota)
                VERBOS_ENTRADA.containsMatchIn(t) && !VERBOS_GASTO.containsMatchIn(t) -> Intencion.Entrada(monto, nota, efectivo)
                else -> Intencion.Gasto(monto, nota, categoria(t), efectivo)
            }
        }
        return when {
            hay(t, "manana") && !hay(t, "hoy") -> Intencion.Manana
            hay(t, "cuanto me queda", "me queda", "cuanto tengo", "como voy", "como ando", "cuanto puedo", "me alcanza", "queda hoy", "saldo de hoy") -> Intencion.Queda
            hay(t, "quien me debe", "me deben", "deudas", "me debe") -> Intencion.Ir(Lugar.MEDEBEN)
            hay(t, "periodo nuevo", "empezar el mes", "ya cobre", "cobre el sueldo") -> Intencion.Ir(Lugar.PERIODO)
            hay(t, "objetivo", "limite") -> Intencion.Ir(Lugar.OBJETIVO)
            hay(t, "plan", "gastos importantes", "pagar al cobrar", "metas", "cuotas", "aguinaldo", "vacaciones", "ingresos") -> Intencion.Ir(Lugar.PLAN)
            hay(t, "dias", "semana", "ayer", "calendario") -> Intencion.Ir(Lugar.DIAS)
            hay(t, "movimientos", "gastos", "entradas", "historial", "que gaste", "lista") -> Intencion.Ir(Lugar.MOVIMIENTOS)
            hay(t, "fondo", "ahorro", "reserva") -> Intencion.Ir(Lugar.FONDO)
            hay(t, "cuentas", "mercado pago", "saldo", "banco", "coincide") -> Intencion.Ir(Lugar.CUENTAS)
            hay(t, "resumen", "compartir", "whatsapp") -> Intencion.Ir(Lugar.RESUMEN)
            hay(t, "taller", "desayuno", "merienda", "muchachos", "pedidos") -> Intencion.Ir(Lugar.TALLER)
            hay(t, "gemini", "inteligencia", "asistente", "charla en vivo", "hablar con") -> Intencion.Ir(Lugar.IA)
            hay(t, "ajustes", "configur", "opciones", "preferencias", "pin", "copia", "exportar", "excel", "pdf", "color", "tema") -> Intencion.Ir(Lugar.MAS)
            hay(t, "ayuda", "que podes", "que sabes", "como se usa", "hola", "buen dia", "buenas") -> Intencion.Ayuda
            else -> Intencion.Otra(texto.trim())
        }
    }

    /** Saca los verbos del principio ("gasté", "me entraron") y las palabras sueltas. */
    fun limpiarNota(detalle: String): String {
        var t = detalle.trim()
        val fuera = Regex("""^(me\s+)?(gast[eé]|gasto|pagu[eé]|pago|compr[eé]|compro|saqu[eé]|puse|cargu[eé]|cobr[eé]|entr[oó]|entraron|ingres[oó]|gan[eé]|recib[ií]|transfirieron|pagaron|dieron|devolvieron|mandaron|deben|debe|prest[eé]|salió|salio)(?![\p{L}])\s*""", RegexOption.IGNORE_CASE)
        repeat(3) { t = t.replace(fuera, "").trim() }
        t = t.replace(Regex("""\b(en efectivo|efectivo|en mano|por transferencia|con mercado pago|por mercado pago)(?![\p{L}])""", RegexOption.IGNORE_CASE), "").trim()
        t = t.replace(Regex("""^(le|les|lo|en|de|del|el|la|los|las|por|para|al|a|un|una|y)\s+""", RegexOption.IGNORE_CASE), "").trim()
        return t.replace(Regex("\\s+"), " ").trim(' ', ',', '.').replaceFirstChar { it.uppercase() }
    }

    fun categoria(t: String): String? = when {
        hay(t, "almuerz", "cena", "comida", "pizza", "cafe", "factura", "desayun", "empanad", "hambur", "helado", "sanguch", "sandwich", "lomo", "rotiser", "delivery", "pedidosya", "merienda", "milanesa", "asado") -> "Comida"
        hay(t, "nafta", "sube", "colectivo", "micro", "uber", "taxi", "remis", "didi", "cabify", "combustible", "gnc", "peaje", "estacionam", "aceite", "gomeria", "mecanic", "repuesto") -> "Transporte"
        hay(t, "super", "almacen", "verduler", "carnicer", "chino", "changomas", "vea", "carrefour", "dia ", "mayorista", "kiosco", "despensa", "panaderia") -> "Súper"
        hay(t, "cine", "bar", "cerveza", "boliche", "salida", "teatro", "recital", "fernet", "vino", "juego", "netflix", "spotify") -> "Salidas"
        hay(t, "farmacia", "remedio", "medic", "dentista", "obra social", "analisis", "consulta", "pastilla") -> "Salud"
        else -> null
    }

    /** Lo que se le muestra a quien pregunta "¿qué podés hacer?" */
    const val AYUDA = "Podés escribirme o dictarme:\n• \"Gasté 5000 en súper\" (o \"en efectivo\")\n• \"Me entraron 20000\"\n• \"Me deben 8000 de facturas\"\n• \"¿Cuánto me queda?\" o \"¿y mañana?\"\n• \"Mostrame el plan\", \"mis cuentas\", \"el fondo\"\n• \"Deshacé lo último\"\nDeslizá a la izquierda para ver los días y a la derecha para el plan."
}
