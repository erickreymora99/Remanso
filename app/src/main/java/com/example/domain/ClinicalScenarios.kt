package com.example.domain

import java.text.Normalizer
import java.util.Locale

enum class ClinicalCategory(val key: String, val label: String) {
    ANSIEDAD_ALERTA("ansiedad", "Ansiedad"),
    COGNICION_FOCO("mente", "Mente"),
    ANIMO_ENERGIA("animo", "Ánimo"),
    SUENO_CUERPO("cuerpo", "Cuerpo")
}

data class ClinicalScenario(
    val id: String,
    val title: String,
    val category: ClinicalCategory,
    val frameworks: List<String>,
    val shortSummary: String,
    val mechanism: String,
    val evidenceSteps: List<String>,
    val whatMaintainsIt: String,
    val whenToConsult: String,
    val keywords: List<String>,
    val chatPrompt: String
)

/**
 * Evidence-based psychological and psychiatric orientation catalog in plain Spanish.
 * Offers testable clinical hypotheses and structured self-management strategies (CBT, ACT, DBT,
 * Behavioral Activation, CBT-I) without replacing professional diagnosis or prescribing treatment.
 */
object ClinicalScenarioCatalog {

    val all: List<ClinicalScenario> = listOf(
        ClinicalScenario(
            id = "ansiedad_anticipatoria",
            title = "Ansiedad anticipatoria",
            category = ClinicalCategory.ANSIEDAD_ALERTA,
            frameworks = listOf("TCC", "ACT", "Neurofisiología"),
            shortSummary = "Tensión mental y corporal antes de que ocurra algo, con escenarios catastróficos repetitivos y urgencia por asegurar certeza.",
            mechanism = "La amígdala y los circuitos de detección de amenaza sobreestiman la probabilidad y el costo de un resultado negativo, mientras subestiman tu capacidad de afrontamiento. El cuerpo activa el eje simpático como si el problema ya estuviera ocurriendo.",
            evidenceSteps = listOf(
                "Separa hechos observables de predicciones: escribe en una línea qué sabes con datos hoy y en otra qué estás suponiendo.",
                "Estima tres desenlaces reales (el peor, el más probable y el manejable) y define un solo plan breve para el más probable.",
                "Reduce conductas de reaseguro repetitivas (revisar lo mismo, pedir confirmación constante) durante un bloque de 20 minutos para tolerar la incertidumbre.",
                "Baja la activación física con exhalación más larga que la inhalación (por ejemplo 4 s al inhalar, 6–8 s al soltar) durante 2 minutos."
            ),
            whatMaintainsIt = "Evitar el evento o buscar certeza absoluta alivia unos minutos, pero le enseña al cerebro que la situación era realmente peligrosa (refuerzo negativo).",
            whenToConsult = "Si limita trabajo, estudio o descanso durante varias semanas, o aparece con síntomas físicos diarios. En psicología y psiquiatría se aborda con TCC estructurada, exposición a la incertidumbre y, si el deterioro es alto, valoración farmacológica.",
            keywords = listOf("anticipar", "anticipatoria", "incertidumbre", "preocupacion", "y si", "va a salir mal", "nervios antes", "miedo al futuro", "catastrof"),
            chatPrompt = "Creo que estoy teniendo ansiedad anticipatoria. Ayúdame a identificar el mecanismo, separar hechos de predicciones y armar un plan concreto con TCC o ACT."
        ),
        ClinicalScenario(
            id = "activacion_autonomica",
            title = "Activación autonómica o crisis de ansiedad",
            category = ClinicalCategory.ANSIEDAD_ALERTA,
            frameworks = listOf("DBT / TIPP", "TCC interoceptiva"),
            shortSummary = "Palpitaciones, opresión en el pecho, falta de aire, mareo, temblor o sensación súbita de alarma intensa.",
            mechanism = "Es una descarga aguda del sistema nervioso simpático (adrenalina y aumento de frecuencia respiratoria). La hiperventilación altera el CO₂ y genera mareo o hormigueo; si la mente interpreta esos síntomas como peligro vital, el ciclo se amplifica en segundos.",
            evidenceSteps = listOf(
                "Corta la fisiología primero (habilidad TIPP de DBT): frío real en frente o mejillas con agua fresca durante 30–60 s para activar el reflejo de inmersión vagal.",
                "Evita inhalaciones profundas forzadas: suelta el aire despacio y alarga la exhalación para normalizar el CO₂.",
                "Reetiqueta la sensación con precisión clínica: «es adrenalina y respuesta simpática; es intensa, no peligrosa por sí sola, y tiende a bajar en minutos».",
                "Fija la atención en estímulos externos neutros (apoyar pies en el suelo, nombrar objetos concretos con forma y color)."
            ),
            whatMaintainsIt = "Vigilar el pulso cada minuto, respirar muy rápido o huir de inmediato de un lugar seguro refuerza el miedo a las propias sensaciones corporales.",
            whenToConsult = "Un primer episodio con dolor torácico, desmayo real o falta de aire sostenida debe descartarse en valoración médica (corazón, tiroides, anemia, fármacos). Si los episodios se repiten o generan miedo a que vuelvan, la TCC interoceptiva y la evaluación psiquiátrica tienen alta eficacia.",
            keywords = listOf("panico", "ataque de panico", "taquicardia", "palpitacion", "falta el aire", "ahogo", "pecho apret", "opresion", "temblor", "adrenalina", "crisis de ansiedad"),
            chatPrompt = "Estoy sintiendo síntomas físicos intensos de ansiedad o activación autonómica. Explícame brevemente qué está pasando en el cuerpo y guíame paso a paso para regularlo."
        ),
        ClinicalScenario(
            id = "rumiacion",
            title = "Rumiación cognitiva y parálisis por análisis",
            category = ClinicalCategory.COGNICION_FOCO,
            frameworks = listOf("TCC", "ACT", "Terapia Metacognitiva"),
            shortSummary = "Darle vueltas una y otra vez al mismo problema o conversación pasada sin llegar a una decisión ni a un paso concreto.",
            mechanism = "Es un estilo de procesamiento repetitivo centrado en preguntas abstractas («¿por qué me pasa esto?») que consume memoria de trabajo y aumenta el afecto negativo sin resolver la causa. A menudo el cerebro la confunde con «estar buscando soluciones».",
            evidenceSteps = listOf(
                "Diferencia resolución de problemas (produce una acción verificable en 10 minutos) de rumiación (repite la misma conclusión con distinta frase).",
                "Aplica defusión cognitiva (ACT): pasa de «esto es un desastre» a «noto el pensamiento repetitivo de que esto es un desastre».",
                "Pospón el análisis a una ventana fija de 15 minutos en el día y anota una sola línea para volver luego.",
                "Redirige la atención a una tarea física o concreta de demanda moderada que interrumpa el bucle verbal."
            ),
            whatMaintainsIt = "Creer que seguir pensando te protege de equivocarte o que «debes entenderlo todo ahora» mantiene encendido el circuito.",
            whenToConsult = "Si ocupa horas diarias, impide dormir o se mezcla con culpa intensa o pensamientos intrusivos no deseados que obligan a realizar comprobaciones (descartar episodio depresivo o TOC con un especialista).",
            keywords = listOf("rumiacion", "rumiar", "darle vueltas", "no puedo parar de pensar", "bucle", "sobrepensar", "sobrepienso", "paralisis por analisis", "obsesion"),
            chatPrompt = "Siento que entré en rumiación cognitiva. Ayúdame a distinguir si estoy resolviendo algo o solo girando en bucle, y cómo cortarlo hoy."
        ),
        ClinicalScenario(
            id = "sobrecarga_ejecutiva",
            title = "Sobrecarga ejecutiva y agotamiento",
            category = ClinicalCategory.ANIMO_ENERGIA,
            frameworks = listOf("Neuropsicología", "Activación Conductual"),
            shortSummary = "Sensación de mente saturada, dificultad para empezar tareas simples, irritabilidad o bloqueo frente a listas largas.",
            mechanism = "Cuando la demanda sostenida supera la recuperación, disminuye la eficiencia de las funciones ejecutivas (planificación, memoria de trabajo, control inhibitorio). No es pereza moral: es fatiga funcional del sistema de regulación y atención.",
            evidenceSteps = listOf(
                "Externaliza toda la carga: saca los pendientes de la cabeza a un papel en 3 minutos y elige solo 1 tarea indispensable hoy.",
                "Reduce fricción de inicio: baja el criterio a un micro-paso de 5 minutos (abrir el documento, enviar un solo mensaje, ordenar una superficie).",
                "Inserta pausas reales sin pantalla cada 60–90 minutos para bajar la fatiga atencional.",
                "Define una hora de cierre concreta para evitar la alerta laboral residual durante la noche."
            ),
            whatMaintainsIt = "Multitarea, perfeccionismo («si no lo hago entero no vale») y usar el descanso solo cuando el cuerpo colapsa.",
            whenToConsult = "Si el bloqueo, la fatiga o la falla de atención llevan meses ocurriendo incluso tras descansar, conviene evaluación médica/psiquiátrica para descartar anemia, hipotiroidismo, apnea del sueño, depresión o TDAH en adultos.",
            keywords = listOf("burnout", "agotamiento", "agotad", "saturad", "sobrecarga", "no puedo empezar", "bloqueo", "funcion ejecutiva", "fatiga mental", "no me concentro"),
            chatPrompt = "Creo que tengo sobrecarga ejecutiva o agotamiento mental. Ayúdame a aterrizar el mecanismo y a bajar mi carga a un plan mínimo realista."
        ),
        ClinicalScenario(
            id = "anhedonia",
            title = "Anhedonia y embotamiento afectivo",
            category = ClinicalCategory.ANIMO_ENERGIA,
            frameworks = listOf("Activación Conductual", "Psiquiatría clínica"),
            shortSummary = "Perder interés o disfrute en cosas que antes importaban, sentir que todo está «plano», en gris o sin motor.",
            mechanism = "En psiquiatría se asocia a una menor reactividad de los circuitos de recompensa y motivación, o a una amortiguación protectora tras estrés o depresión prolongada. El error intuitivo es esperar «tener ganas» para actuar, cuando el sistema precisamente no genera esa señal anticipatoria.",
            evidenceSteps = listOf(
                "Usa el principio central de Activación Conductual: primero va una acción breve guiada por valor o rutina, y la energía o el interés suelen responder después.",
                "Registra dos indicadores simples tras cada actividad (0–10): placer y sensación de dominio o utilidad; muchas veces el dominio vuelve antes que el placer.",
                "Sostén tres pilares fisiológicos mínimos: luz natural al despertar, una comida estructurada y 10–15 minutos de movimiento suave.",
                "Evita aislarte por completo: un contacto breve sin exigencia mantiene anclas externas."
            ),
            whatMaintainsIt = "Quedarse inactivo esperando motivación o retraerse socialmente reduce todavía más los estímulos reforzantes y profundiza el aplanamiento.",
            whenToConsult = "Si dura más de 2 semanas casi todos los días, se acompaña de cambios de sueño/apetito, culpa excesiva o ideas de desesperanza, merece valoración formal por psicología o psiquiatría (incluido tamizaje como PHQ-9 y descartar causas médicas o efecto secundario de fármacos).",
            keywords = listOf("anhedonia", "vacio", "sin ganas", "nada me motiva", "plano", "embotamiento", "indiferente", "apatico", "apatia", "depresion", "no disfruto"),
            chatPrompt = "Estoy sintiendo falta de ganas o embotamiento afectivo (posible anhedonia). Explícame por qué ocurre clínicamente y armemos una activación conductual mínima para hoy."
        ),
        ClinicalScenario(
            id = "evitacion",
            title = "Evitación experiencial y posposición ansiosa",
            category = ClinicalCategory.ANSIEDAD_ALERTA,
            frameworks = listOf("TCC", "ACT"),
            shortSummary = "Postergar conversaciones, tareas o lugares no por falta de tiempo, sino para no sentir incomodidad, culpa o temor a fallar.",
            mechanism = "Funciona por refuerzo negativo: al evitar la situación baja de golpe la ansiedad, lo que premia la conducta de evasión. A corto plazo parece un alivio, pero a mediano plazo encoge el margen de vida y aumenta la anticipación de amenaza.",
            evidenceSteps = listOf(
                "Nombra con honestidad qué emoción estás intentando no sentir (vergüenza, incertidumbre, frustración, miedo al juicio).",
                "Construye una escalera gradual: divide lo evitado en 3–4 peldaños pequeños y ejecuta solo el primero (incomodidad manejable de 3–5/10).",
                "Quédate en la tarea el tiempo suficiente para comprobar qué ocurre realmente, sin huir en el pico inicial.",
                "Conecta el paso con un valor concreto propio en vez de la obligación abstracta."
            ),
            whatMaintainsIt = "Usar distracciones intensas o perfeccionismo como excusa para retrasar el contacto real con la situación.",
            whenToConsult = "Si la evitación ya te hace faltar a compromisos clave, citas médicas, estudio o relaciones importantes, la exposición gradual acompañada en TCC o ACT suele desbloquear el ciclo.",
            keywords = listOf("evitacion", "evitar", "posterg", "procrastin", "evado", "esquivar", "no quiero enfrentar", "posponer"),
            chatPrompt = "Siento que estoy evitando algo para no incomodarme. Ayúdame a desarmar el ciclo de evitación y diseñar un primer paso gradual de exposición."
        ),
        ClinicalScenario(
            id = "insomnio_circadiano",
            title = "Insomnio de mantenimiento y desfase circadiano",
            category = ClinicalCategory.SUENO_CUERPO,
            frameworks = listOf("CBT-I", "Cronobiología"),
            shortSummary = "Despertar en mitad de la noche con la mente encendida, tardar mucho en conciliar o sentir el reloj biológico corrido.",
            mechanism = "Con el tiempo el cerebro asocia la cama con vigilia y preocupación (hiperactivación condicionada). Además, horarios irregulares de despertar y poca luz matutina debilitan la señal circadiana y la presión homeostática de sueño (adenosina).",
            evidenceSteps = listOf(
                "Control de estímulos (CBT-I): si llevas ~20 minutos despierto e inquieto, sal de la cama con luz muy tenue y haz algo calmo y aburrido hasta sentir somnolencia real.",
                "Fija un ancla de despertar estable (incluso tras una mala noche) y exponte a luz natural en los primeros 30–60 minutos.",
                "Quita el reloj de la vista durante la madrugada para cortar el cálculo ansioso de «cuántas horas me quedan».",
                "Evita siestas largas tardías y cafeína en la segunda mitad del día."
            ),
            whatMaintainsIt = "Quedarse en la cama forzando el sueño, compensar durmiendo hasta tarde al día siguiente o revisar pantallas intensas en la madrugada.",
            whenToConsult = "Si ocurre 3 o más noches por semana durante más de un mes, el tratamiento de primera línea es CBT-I (terapia cognitivo-conductual para el insomnio). Consulta médica si hay ronquidos fuertes/pausas respiratorias, piernas inquietas o cambios bruscos de necesidad de sueño.",
            keywords = listOf("insomnio", "no puedo dormir", "desvelo", "me despierto de madrugada", "circadiano", "sueno roto", "dormir mal"),
            chatPrompt = "Estoy teniendo problemas de sueño o desvelos nocturnos. Explícame el enfoque clínico CBT-I / circadiano y qué ajuste concreto conviene probar primero."
        ),
        ClinicalScenario(
            id = "autocritica",
            title = "Autocrítica severa y sesgos cognitivos",
            category = ClinicalCategory.COGNICION_FOCO,
            frameworks = listOf("TCC", "Terapia centrada en la compasión"),
            shortSummary = "Juicio interno implacable, comparaciones automáticas, culpa desproporcionada o sensación de «no ser suficiente».",
            mechanism = "Aparecen distorsiones cognitivas típicas: pensamiento todo-o-nada, generalización excesiva, lectura de mente o filtro mental que magnifica fallos y descarta logros reales. Suele activarse un sistema interno de amenaza que cree erróneamente que criticarse evita errores.",
            evidenceSteps = listOf(
                "Identifica la distorsión exacta en el pensamiento (por ejemplo, todo-o-nada o catastrofización) para verla como patrón cognitivo y no como hecho.",
                "Contrastación de evidencia: anota 2 datos verificables que contradigan la frase dura y 1 factor de contexto externo (cansancio, carga, falta de sueño).",
                "Redacta una reformulación realista (no positiva a la fuerza): precisa, proporcional y orientada al aprendizaje.",
                "Cambia el tono motivador: habla contigo con la misma firmeza justa que usarías con alguien a quien respetas."
            ),
            whatMaintainsIt = "Confundir exigencia rígida con eficacia y suponer que un pensamiento muy convincente o cargado de culpa es necesariamente cierto.",
            whenToConsult = "Si la vergüenza o autocrítica es constante, viene con tristeza persistente o deteriora tu descanso y relaciones, la psicoterapia (TCC o centrada en la compasión) ayuda a recalibrar esas reglas nucleares.",
            keywords = listOf("autocritica", "no sirvo", "fracas", "no soy suficiente", "culpa", "verguenza", "distorsion", "perfeccionismo", "comparo", "todo o nada"),
            chatPrompt = "Estoy con mucha autocrítica y pensamientos rígidos. Ayúdame a identificar los sesgos cognitivos posibles y a hacer una reestructuración realista con TCC."
        ),
        ClinicalScenario(
            id = "disociacion_congelamiento",
            title = "Congelamiento o disociación leve",
            category = ClinicalCategory.SUENO_CUERPO,
            frameworks = listOf("Regulación autonómica", "Neuropsicología del estrés"),
            shortSummary = "Sentirse «desconectado», como en piloto automático, mirando la escena desde lejos o físicamente paralizado ante saturación.",
            mechanism = "Cuando el sistema nervioso percibe sobrecarga que no logra resolver ni luchando ni huyendo, puede pasar a una respuesta de apagado o desconexión amortiguadora (hipoarousal / desrealización transitoria).",
            evidenceSteps = listOf(
                "Prioriza anclaje físico seguro e inmediato: sentir temperatura (taza tibia o agua fresca en manos), peso de los pies contra el piso y contacto de la espalda con la silla.",
                "Nombra en voz baja o por escrito 5 cosas concretas del lugar actual, la fecha y tu postura real.",
                "Introduce movimiento voluntario suave y rítmico (caminar despacio, abrir y cerrar las manos) para salir gradualmente de la inmovilidad.",
                "Reduce estímulos innecesarios (pantallas múltiples, ruido fuerte) hasta recuperar claridad."
            ),
            whatMaintainsIt = "Asustarse por la sensación de extrañeza (que aumenta la hiperalerta) o forzarse a tomar decisiones complejas mientras la conexión sigue baja.",
            whenToConsult = "Si los episodios de despersonalización, desrealización o lagunas ocurren con frecuencia, tras trauma previo o en contextos de ansiedad severa, conviene evaluación especializada en psiquiatría o psicología clínica.",
            keywords = listOf("disociacion", "disociad", "irreal", "piloto automatico", "congelamiento", "paralizad", "desconectad", "desrealizacion", "despersonalizacion", "entumecid"),
            chatPrompt = "Siento desconexión o sensación de piloto automático (como congelamiento o disociación leve). Explícame qué ocurre y guíame con pasos concretos para volver al presente."
        )
    )

    fun byCategory(category: ClinicalCategory?): List<ClinicalScenario> =
        if (category == null) all else all.filter { it.category == category }

    fun suggestForText(text: String, maxResults: Int = 2): List<ClinicalScenario> {
        val norm = normalize(text)
        if (norm.length < 4) return emptyList()
        return all
            .map { scenario ->
                val hits = scenario.keywords.count { kw -> kw in norm }
                scenario to hits
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(maxResults)
            .map { it.first }
    }

    fun toPromptContext(text: String): String {
        val matches = suggestForText(text, maxResults = 2)
        if (matches.isEmpty()) return ""
        return matches.joinToString("\n") { s ->
            "- Hipótesis orientativa posible: ${s.title} (${s.frameworks.joinToString(", ")}). Mecanismo breve: ${s.mechanism.take(180)} Estrategia clave: ${s.evidenceSteps.firstOrNull().orEmpty()}"
        }
    }

    private fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
    }
}
