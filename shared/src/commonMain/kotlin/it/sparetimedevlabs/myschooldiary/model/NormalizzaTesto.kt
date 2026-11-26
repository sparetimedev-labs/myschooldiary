package it.sparetimedevlabs.myschooldiary.model

object NormalizzaTesto {
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun pulisciSpazi(testo: String): String =
        WHITESPACE_REGEX.replace(testo.trim(), " ")

    fun normalizza(testo: String): String =
        pulisciSpazi(testo).lowercase()
}
