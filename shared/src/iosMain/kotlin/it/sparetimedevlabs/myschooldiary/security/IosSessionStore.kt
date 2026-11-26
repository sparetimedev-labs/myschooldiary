package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import kotlinx.cinterop.COpaquePointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.set
import kotlinx.cinterop.value
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.CoreFoundation.CFDictionaryCreate
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
class IosSessionStore(
    private val serviceName: String = "it.sparetimedevlabs.myschooldiary.session",
    private val json: Json = Json { ignoreUnknownKeys = true },
) : SessionStore {

    companion object {
        private const val ACCOUNT_SESSION_TOKEN = "session_token"
        private const val ACCOUNT_METADATA = "account_metadata"
        private const val ACCOUNT_QUICK_UNLOCK = "quick_unlock_state"
        private const val ERR_SEC_MISSING_ENTITLEMENT = -34018
    }

    private val fallbackDefaults by lazy {
        platform.Foundation.NSUserDefaults(suiteName = "$serviceName.fallback")
    }

    private fun MemScope.createCfDictionary(
        entries: List<Pair<CFTypeRef?, CFTypeRef?>>
    ): CFDictionaryRef? {
        val count = entries.size.toLong()
        val keys = allocArray<COpaquePointerVar>(count)
        val values = allocArray<COpaquePointerVar>(count)
        entries.forEachIndexed { index, (key, value) ->
            keys[index] = key
            values[index] = value
        }
        return CFDictionaryCreate(
            kCFAllocatorDefault,
            keys,
            values,
            count,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        )
    }

    private fun saveItem(account: String, stringValue: String) {
        val nsData = (stringValue as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return

        deleteItem(account)

        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(account as NSString)
        val dataCf = CFBridgingRetain(nsData)

        try {
            val status = memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                        Pair(kSecAttrAccount, accountCf),
                        Pair(kSecAttrAccessible, kSecAttrAccessibleWhenUnlockedThisDeviceOnly),
                        Pair(kSecValueData, dataCf),
                    )
                )
                try {
                    SecItemAdd(dict, null)
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
            if (status != errSecSuccess) {
                fallbackDefaults.setObject(stringValue, forKey = account)
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
            if (accountCf != null) CFBridgingRelease(accountCf)
            if (dataCf != null) CFBridgingRelease(dataCf)
        }
    }

    private fun readItem(account: String): String? {
        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(account as NSString)

        return try {
            memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                        Pair(kSecAttrAccount, accountCf),
                        Pair(kSecMatchLimit, kSecMatchLimitOne),
                        Pair(kSecReturnData, kCFBooleanTrue),
                    )
                )
                try {
                    val result = alloc<CFTypeRefVar>()
                    val status = SecItemCopyMatching(dict, result.ptr)
                    if (status == errSecSuccess && result.value != null) {
                        val nsData = CFBridgingRelease(result.value) as? NSData
                        if (nsData != null) {
                            NSString.create(data = nsData, encoding = NSUTF8StringEncoding) as? String
                        } else null
                    } else {
                        fallbackDefaults.stringForKey(account)
                    }
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
            if (accountCf != null) CFBridgingRelease(accountCf)
        }
    }

    private fun deleteItem(account: String) {
        fallbackDefaults.removeObjectForKey(account)
        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(account as NSString)

        try {
            memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                        Pair(kSecAttrAccount, accountCf),
                    )
                )
                try {
                    SecItemDelete(dict)
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
            if (accountCf != null) CFBridgingRelease(accountCf)
        }
    }

    override fun salvaSessione(sessione: SessioneToken) {
        val jsonStr = json.encodeToString(sessione)
        saveItem(ACCOUNT_SESSION_TOKEN, jsonStr)
    }

    override fun leggiSessione(): SessioneToken? {
        val jsonStr = readItem(ACCOUNT_SESSION_TOKEN) ?: return null
        return try {
            json.decodeFromString<SessioneToken>(jsonStr)
        } catch (_: Exception) {
            null
        }
    }

    override fun cancellaSessione() {
        deleteItem(ACCOUNT_SESSION_TOKEN)
    }

    override fun salvaAccount(codiceScuola: String, username: String) {
        val account = SessionAccount(codiceScuola = codiceScuola, username = username)
        val jsonStr = json.encodeToString(account)
        saveItem(ACCOUNT_METADATA, jsonStr)
    }

    override fun leggiAccount(): SessionAccount? {
        val jsonStr = readItem(ACCOUNT_METADATA) ?: return null
        return try {
            json.decodeFromString<SessionAccount>(jsonStr)
        } catch (_: Exception) {
            null
        }
    }

    override fun cancellaAccount() {
        deleteItem(ACCOUNT_METADATA)
    }

    override fun salvaQuickUnlock(
        enrolledQuickUnlock: Boolean,
        enrolledMode: String?,
        enrolledDomainState: String?,
    ) {
        val enrollment = QuickUnlockEnrollment(
            enrolledQuickUnlock = enrolledQuickUnlock,
            enrolledMode = enrolledMode,
            enrolledDomainState = enrolledDomainState,
        )
        val jsonStr = json.encodeToString(enrollment)
        saveItem(ACCOUNT_QUICK_UNLOCK, jsonStr)
    }

    override fun leggiQuickUnlock(): QuickUnlockEnrollment {
        val jsonStr = readItem(ACCOUNT_QUICK_UNLOCK)
            ?: return QuickUnlockEnrollment(enrolledQuickUnlock = false)
        return try {
            json.decodeFromString<QuickUnlockEnrollment>(jsonStr)
        } catch (_: Exception) {
            QuickUnlockEnrollment(enrolledQuickUnlock = false)
        }
    }

    override fun cancella() {
        fallbackDefaults.removeObjectForKey(ACCOUNT_SESSION_TOKEN)
        fallbackDefaults.removeObjectForKey(ACCOUNT_METADATA)
        fallbackDefaults.removeObjectForKey(ACCOUNT_QUICK_UNLOCK)
        fallbackDefaults.removePersistentDomainForName("$serviceName.fallback")
        val serviceCf = CFBridgingRetain(serviceName as NSString)
        try {
            memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                    )
                )
                try {
                    SecItemDelete(dict)
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
        }
    }
}
