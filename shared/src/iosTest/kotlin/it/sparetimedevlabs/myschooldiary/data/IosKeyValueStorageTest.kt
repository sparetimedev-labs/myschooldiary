package it.sparetimedevlabs.myschooldiary.data

import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest

class IosKeyValueStorageTest : KeyValueStorageContractTest() {
    private val suiteName = "it.sparetimedevlabs.myschooldiary.test.keyvaluestorage"
    private val userDefaults = NSUserDefaults(suiteName = suiteName) ?: NSUserDefaults.standardUserDefaults

    override fun createStorage(): KeyValueStorage = IosKeyValueStorage(userDefaults)

    @AfterTest
    fun tearDown() {
        userDefaults.removePersistentDomainForName(suiteName)
    }
}
