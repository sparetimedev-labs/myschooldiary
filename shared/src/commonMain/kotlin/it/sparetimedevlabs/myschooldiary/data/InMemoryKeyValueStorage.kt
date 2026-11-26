package it.sparetimedevlabs.myschooldiary.data

class InMemoryKeyValueStorage : KeyValueStorage {
    private val data = mutableMapOf<String, Any?>()

    override fun getString(key: String, defaultValue: String?): String? {
        val value = data[key]
        return if (value is String) value else defaultValue
    }

    override fun putString(key: String, value: String?) {
        if (value != null) {
            data[key] = value
        } else {
            data.remove(key)
        }
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        val value = data[key]
        return if (value is Boolean) value else defaultValue
    }

    override fun putBoolean(key: String, value: Boolean) {
        data[key] = value
    }

    override fun getInt(key: String, defaultValue: Int): Int {
        val value = data[key]
        return when (value) {
            is Int -> value
            is Number -> value.toInt()
            else -> defaultValue
        }
    }

    override fun putInt(key: String, value: Int) {
        data[key] = value
    }

    override fun getLong(key: String, defaultValue: Long): Long {
        val value = data[key]
        return when (value) {
            is Long -> value
            is Number -> value.toLong()
            else -> defaultValue
        }
    }

    override fun putLong(key: String, value: Long) {
        data[key] = value
    }

    override fun remove(key: String) {
        data.remove(key)
    }

    override fun clear() {
        data.clear()
    }
}
