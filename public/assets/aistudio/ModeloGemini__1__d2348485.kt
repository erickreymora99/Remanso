package com.example.core

import com.example.ai.SafetyGuard
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content

class ModeloGemini : Modelo {
    override suspend fun pedir(sistema: String, texto: String, profundo: Boolean): String =
        Firebase.ai.generativeModel(
            modelName = if (profundo) "gemini-4-hydrogen" else "gemini-3.5-flash-lite",
            systemInstruction = content { text(sistema) }
        ).generateContent(texto).text.orEmpty()
}

private val RIESGO_EXTRA = Regex("me (quiero|voy a) matar|acabar con mi vida|me corte")

fun crearOrquestador() = Orquestador(ModeloGemini()) {
    SafetyGuard.evaluateRisk(it) || RIESGO_EXTRA.containsMatchIn(normalizar(it))
}
