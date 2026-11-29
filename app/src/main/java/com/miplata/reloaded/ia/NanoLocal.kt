package com.miplata.reloaded.ia

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ModelPreference
import com.google.mlkit.genai.prompt.ModelReleaseStage
import com.google.mlkit.genai.prompt.SystemInstruction
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.google.mlkit.genai.prompt.generationConfig
import com.google.mlkit.genai.prompt.modelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Gemini Nano en el teléfono, a través de AICore (el servicio de IA de Android).
 *  La IA NO viene adentro de la app: Android ya la tiene instalada y la app se la pide prestada.
 *  Anda sin internet y sin clave. Si el teléfono no la tiene, todo devuelve null y la app sigue como siempre. */
object NanoLocal {
    enum class Estado { DESCONOCIDO, DISPONIBLE, DESCARGANDO, SE_PUEDE_BAJAR, NO_DISPONIBLE }

    @Volatile var estado = Estado.DESCONOCIDO; private set
    /** "Preview · Fast" o "Estable" */
    @Volatile var cual = ""; private set
    private var modelo: GenerativeModel? = null
    private val candado = Mutex()
    private val fondo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Primero el modelo nuevo (Preview, rápido, en la NPU), después el estable. */
    private val opciones = listOf(
        "Preview · Fast" to (ModelReleaseStage.PREVIEW to ModelPreference.FAST),
        "Estable · Fast" to (ModelReleaseStage.STABLE to ModelPreference.FAST),
        "Estable" to (ModelReleaseStage.STABLE to ModelPreference.FULL),
    )

    private fun cliente(etapa: Int, pref: Int): GenerativeModel =
        Generation.getClient(generationConfig { modelConfig = modelConfig { releaseStage = etapa; preference = pref } })

    /** Busca un modelo que ande. Si alguno se puede bajar, arranca la descarga en segundo plano. */
    suspend fun preparar(): Estado = candado.withLock {
        if (estado == Estado.DISPONIBLE && modelo != null) return estado
        var bajable: GenerativeModel? = null; var nombreBajable = ""
        var descargando = false
        for ((nombre, par) in opciones) {
            val m = runCatching { cliente(par.first, par.second) }.getOrNull() ?: continue
            when (runCatching { m.checkStatus() }.getOrDefault(FeatureStatus.UNAVAILABLE)) {
                FeatureStatus.AVAILABLE -> { modelo = m; cual = nombre; estado = Estado.DISPONIBLE; return estado }
                FeatureStatus.DOWNLOADING -> descargando = true
                FeatureStatus.DOWNLOADABLE -> if (bajable == null) { bajable = m; nombreBajable = nombre }
            }
        }
        estado = when {
            descargando -> Estado.DESCARGANDO
            bajable != null -> {
                val m = bajable; cual = nombreBajable
                fondo.launch { runCatching { m.download().collect { s -> if (s is DownloadStatus.DownloadCompleted) { estado = Estado.DESCONOCIDO } } } }
                Estado.DESCARGANDO
            }
            else -> Estado.NO_DISPONIBLE
        }
        estado
    }

    /** Le pregunta a Gemini Nano con tus datos. null = el teléfono no la tiene (o todavía se está bajando). */
    suspend fun preguntar(contexto: String, historial: List<Gemini.Mensaje>, pregunta: String): String? {
        if (preparar() != Estado.DISPONIBLE) return null
        val m = modelo ?: return null
        /* Nano entiende hasta unos 4000 tokens: se recortan los datos y la charla anterior */
        val sistema = Gemini.instrucciones(contexto.take(5000), porVoz = false) +
            "\nNo podés anotar nada vos: si quiere anotar un gasto, decile que lo escriba así: \"gasté 5000 en súper\"."
        val charla = historial.takeLast(6).joinToString("\n") { (if (it.deVos) "Persona: " else "Vos: ") + it.texto.take(400) }
        val texto = (if (charla.isNotBlank()) "Charla hasta ahora:\n$charla\n\n" else "") + "Persona: $pregunta\nVos:"
        val r = runCatching {
            m.generateContent(generateContentRequest(SystemInstruction(sistema), TextPart(texto)) {
                temperature = 0.3f; maxOutputTokens = 400
            })
        }.getOrElse { e -> estado = Estado.DESCONOCIDO; modelo = null; throw e }
        return r.candidates.firstOrNull()?.text?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun textoEstado(): String = when (estado) {
        Estado.DISPONIBLE -> "✅ Gemini Nano listo en tu teléfono ($cual). Contesta sin internet."
        Estado.DESCARGANDO -> "⏳ Android está bajando Gemini Nano. Puede tardar; mientras tanto se usa la IA por internet si cargaste la clave."
        Estado.SE_PUEDE_BAJAR -> "Gemini Nano se puede bajar en este teléfono."
        Estado.NO_DISPONIBLE -> "Este teléfono no tiene Gemini Nano disponible. Se usa la IA por internet si cargaste la clave."
        Estado.DESCONOCIDO -> "Revisando si tu teléfono tiene Gemini Nano…"
    }
}
