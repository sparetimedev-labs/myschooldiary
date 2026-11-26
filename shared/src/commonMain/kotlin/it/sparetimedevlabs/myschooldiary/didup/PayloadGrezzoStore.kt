package it.sparetimedevlabs.myschooldiary.didup

open class PayloadGrezzoStore(
    val debug: Boolean = false,
    private val saver: ((String) -> Unit)? = null,
    private val reader: (() -> String?)? = null,
) {
    private var inMemory: String? = null

    open fun salva(body: String) {
        if (!debug) return
        if (saver != null) {
            try {
                saver.invoke(body)
            } catch (_: Exception) {
            }
        } else {
            inMemory = body
        }
    }

    open fun leggi(): String? {
        if (!debug) return null
        return if (reader != null) {
            try {
                reader.invoke()
            } catch (_: Exception) {
                null
            }
        } else {
            inMemory
        }
    }
}
