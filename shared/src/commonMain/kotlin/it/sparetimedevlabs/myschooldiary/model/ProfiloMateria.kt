package it.sparetimedevlabs.myschooldiary.model

data class ProfiloMateria(
    val pkMateria: String,
    val materia: String,
    val icona: String?,
    val colore: Int
) {
    val haNessunaIcona: Boolean get() = icona == NESSUNA_ICONA
    val iconaEffettiva: String? get() = if (icona == NESSUNA_ICONA) null else icona

    companion object {
        const val NESSUNA_ICONA = "nessuna"
    }
}

private val COMPARATOR_RAPPRESENTANTE_MATERIA: Comparator<ProfiloMateria> =
    compareByDescending<ProfiloMateria> {
        when {
            it.iconaEffettiva != null -> 2
            it.icona != null -> 1
            else -> 0
        }
    }
        .thenByDescending {
            val pulito = NormalizzaTesto.pulisciSpazi(it.materia)
            pulito.any { c -> c.isLowerCase() } && pulito.any { c -> c.isUpperCase() }
        }
        .thenByDescending { it.materia == NormalizzaTesto.pulisciSpazi(it.materia) }
        .thenBy { it.pkMateria }

private fun ProfiloMateria.conNomePulito(): ProfiloMateria {
    val pulito = NormalizzaTesto.pulisciSpazi(materia)
    return if (pulito == materia) this else copy(materia = pulito)
}

/**
 * Deduplica una lista di [ProfiloMateria] per nome normalizzato ([NormalizzaTesto.normalizza]),
 * scegliendo in modo deterministico il rappresentante migliore e ripulendo gli spazi del nome.
 */
fun deduplicaProfiliMateria(profili: List<ProfiloMateria>): List<ProfiloMateria> {
    if (profili.size <= 1) {
        return profili.map { it.conNomePulito() }
    }
    val gruppi = linkedMapOf<String, MutableList<ProfiloMateria>>()
    for (profilo in profili) {
        val norm = NormalizzaTesto.normalizza(profilo.materia)
        val chiave = norm.ifEmpty { profilo.pkMateria }
        gruppi.getOrPut(chiave) { mutableListOf() }.add(profilo)
    }
    return gruppi.values.map { gruppo ->
        gruppo.minWith(COMPARATOR_RAPPRESENTANTE_MATERIA).conNomePulito()
    }
}

/**
 * Indice per risolvere il [ProfiloMateria] di un compito prima per `pkMateria` esatto
 * e, in fallback, per nome materia normalizzato.
 */
class IndiceProfiliMateria(profili: List<ProfiloMateria>) {
    private val perPk: Map<String, ProfiloMateria> = profili.associateBy { it.pkMateria }
    private val perNome: Map<String, ProfiloMateria> = deduplicaProfiliMateria(profili)
        .associateBy { NormalizzaTesto.normalizza(it.materia) }

    fun trova(pkMateria: String, materia: String): ProfiloMateria? =
        perPk[pkMateria] ?: perNome[NormalizzaTesto.normalizza(materia)]
}
