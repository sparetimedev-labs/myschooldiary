package it.sparetimedevlabs.myschooldiary.model

import it.sparetimedevlabs.myschooldiary.security.CryptoPrimitives

object ChiaveCompito {
    fun calcola(dataAssegnazione: String, pkMateria: String, testo: String): String {
        val normalizedText = NormalizzaTesto.normalizza(testo)
        val input = "$dataAssegnazione|$pkMateria|$normalizedText"
        val digest = CryptoPrimitives.sha256(input.encodeToByteArray())
        return digest.joinToString("") { byte ->
            byte.toUByte().toString(16).padStart(2, '0')
        }
    }
}
