package it.sparetimedevlabs.myschooldiary.data

import platform.Foundation.NSUserDefaults

class IosKeyValueStorage(
    private val userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults
) : KeyValueStorage {

    override fun getString(key: String, defaultValue: String?): String? =
        userDefaults.stringForKey(key) ?: defaultValue

    override fun putString(key: String, value: String?) {
        if (value != null) {
            userDefaults.setObject(value, forKey = key)
        } else {
            userDefaults.removeObjectForKey(key)
        }
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        if (userDefaults.objectForKey(key) == null) {
            return defaultValue
        }
        return userDefaults.boolForKey(key)
    }

    override fun putBoolean(key: String, value: Boolean) {
        userDefaults.setBool(value, forKey = key)
    }

    override fun getInt(key: String, defaultValue: Int): Int {
        if (userDefaults.objectForKey(key) == null) {
            return defaultValue
        }
        return userDefaults.integerForKey(key).toInt()
    }

    override fun putInt(key: String, value: Int) {
        userDefaults.setInteger(value.toLong(), forKey = key)
    }

    override fun getLong(key: String, defaultValue: Long): Long {
        if (userDefaults.objectForKey(key) == null) {
            return defaultValue
        }
        return userDefaults.integerForKey(key)
    }

    override fun putLong(key: String, value: Long) {
        userDefaults.setInteger(value, forKey = key)
    }

    override fun remove(key: String) {
        userDefaults.removeObjectForKey(key)
    }

    override fun clear() {
        val dictionary = userDefaults.dictionaryRepresentation()
        for ((key, _) in dictionary) {
            if (key is String) {
                userDefaults.removeObjectForKey(key)
            }
        }
    }
}
