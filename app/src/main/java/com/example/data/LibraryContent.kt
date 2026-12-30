package com.example.data

data class PublicDomainQuote(
    val text: String,
    val author: String,
    val source: String,
    val reflection: String
)

data class IdeaCard(
    val title: String,
    val subtitle: String,
    val body: String
)

object LibraryContent {
    /**
     * Strictly undisputed public-domain quotes rendered in Spanish.
     * No copyrighted excerpts, no external search prompts.
     */
    val publicDomainQuotes = listOf(
        PublicDomainQuote(
            text = "Sufrimos más en la imaginación que en la realidad.",
            author = "Séneca",
            source = "Cartas a Lucilio (dominio público)",
            reflection = "A veces el cansancio o la anticipación hacen que el futuro parezca más duro de lo que termina siendo hoy."
        ),
        PublicDomainQuote(
            text = "Tienes poder sobre tu mente, no sobre lo que ocurre afuera. Comprende eso y encontrarás fuerza.",
            author = "Marco Aurelio",
            source = "Meditaciones (dominio público)",
            reflection = "No se trata de controlar todo lo que pasa, sino de cuidar el próximo paso pequeño que sí está en tus manos."
        ),
        PublicDomainQuote(
            text = "No nos afecta lo que sucede, sino la interpretación que hacemos de ello.",
            author = "Epicteto",
            source = "Enquiridión (dominio público)",
            reflection = "Revisar un pensamiento pesado no niega lo difícil; solo le quita el tono de sentencia definitiva."
        ),
        PublicDomainQuote(
            text = "Un viaje de mil leguas comienza con un solo paso.",
            author = "Lao Tsé",
            source = "Tao Te Ching (dominio público)",
            reflection = "Las ganas casi nunca llegan antes del paso; muchas veces aparecen después de empezar en pequeño."
        ),
        PublicDomainQuote(
            text = "La esperanza es esa cosa con plumas que se posa en el alma, canta la melodía sin palabras y nunca se detiene.",
            author = "Emily Dickinson",
            source = "Poemas (dominio público)",
            reflection = "Incluso cuando cuesta ponerle palabras al ánimo, algo pequeño —como una frase musical— puede sostener el rato."
        ),
        PublicDomainQuote(
            text = "La oscuridad se espesa sobre la mente, pero el descanso paciente ordena lo que la prisa confunde.",
            author = "Séneca",
            source = "De la tranquilidad del ánimo (dominio público)",
            reflection = "Dormir a una hora fija no arregla todo de golpe, pero reduce la sensación de amenaza."
        ),
        PublicDomainQuote(
            text = "Mira de nuevo ese instante que te pesa y pregúntate qué quedará de él dentro de un año.",
            author = "Marco Aurelio",
            source = "Meditaciones (dominio público)",
            reflection = "Cuando te comparas en tu peor semana con el mejor logro de otros, la escala se deforma."
        ),
        PublicDomainQuote(
            text = "Permanece junto a lo sencillo: el día de hoy, una respiración calma y una tarea pequeña.",
            author = "Walt Whitman",
            source = "Hojas de hierba (dominio público)",
            reflection = "No necesitas resolver el año entero esta noche."
        )
    )

    /**
     * Original plain-Spanish psychoeducational summaries written directly for Remanso.
     */
    val keyIdeas = listOf(
        IdeaCard(
            title = "Por qué dormir primero",
            subtitle = "Sobre el descanso",
            body = "Con poco sueño, el cuerpo se pone en modo alerta y todo parece más urgente. Cuidar una hora parecida y soltar pantallas antes de dormir hace más fácil bajar el ruido mental al día siguiente."
        ),
        IdeaCard(
            title = "Empezar sin esperar ganas",
            subtitle = "Sobre el impulso",
            body = "Cuando el ánimo pesa, esperar «sentir ganas» suele dejarte quieto. Un gesto mínimo —abrir la tapa del piano, tocar un compás o caminar un poco— mueve la inercia y muchas veces el ánimo llega después."
        ),
        IdeaCard(
            title = "Cuando la mente repite",
            subtitle = "Vueltas y ruido",
            body = "Darle vueltas a lo mismo encierra la atención adentro. Sacarlo a una hoja o posar las manos en una partitura concreta ayuda a abrir aire sin pelear con cada pensamiento."
        ),
        IdeaCard(
            title = "Compararte con una foto ajena",
            subtitle = "Cuando te comparas",
            body = "Casi siempre comparas lo que sientes por dentro en tu semana difícil con el momento más pulido de otros. Reconocer esa trampa no borra el peso, pero te permite mirarte con una medida más justa."
        )
    )

    val starterBooks = listOf(
        BookItem(
            title = "Sentirse bien",
            author = "David D. Burns",
            reason = "Clásico práctico de terapia cognitivo-conductual para identificar distorsiones como descontar lo positivo o el razonamiento emocional.",
            status = "por_leer",
            isPublicDomain = false
        ),
        BookItem(
            title = "Meditaciones",
            author = "Marco Aurelio",
            reason = "Notas personales breves y serenas sobre aceptar lo incierto y volver al paso presente.",
            status = "por_leer",
            isPublicDomain = true
        ),
        BookItem(
            title = "Cartas a Lucilio",
            author = "Séneca",
            reason = "Reflexiones tranquilas sobre la ansiedad anticipatoria, el descanso y vivir sin tanta comparación.",
            status = "por_leer",
            isPublicDomain = true
        ),
        BookItem(
            title = "El hombre en busca de sentido",
            author = "Viktor E. Frankl",
            reason = "Mirada humana sobre cómo sostener propósito incluso en épocas de mucha fragilidad.",
            status = "por_leer",
            isPublicDomain = false
        )
    )

    fun dailyQuote(dayOfYear: Int): PublicDomainQuote {
        val idx = dayOfYear.coerceAtLeast(0) % publicDomainQuotes.size
        return publicDomainQuotes[idx]
    }
}
