package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import kotlinx.cinterop.BetaInteropApi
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
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.Security.SecAccessControlCreateWithFlags
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAccessControlUserPresence
import platform.Security.kSecAttrAccessControl
import platform.Security.kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecUseAuthenticationContext
import platform.Security.kSecValueData

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosSecretStore(
    private val serviceName: String = "it.sparetimedevlabs.myschooldiary.secret",
    private val sessionStore: SessionStore? = null,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val contextFactory: (() -> LAContext)? = null,
    private val passcodeSetChecker: (() -> Boolean)? = null,
    private val biometryEnrolledChecker: (() -> Boolean)? = null,
    private val domainStateProvider: (() -> String?)? = null,
) : SecretStore {

    companion object {
        const val ACCOUNT_PROTECTED_CREDENTIALS = "protected_credentials"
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

    private fun getLAContext(): LAContext = contextFactory?.invoke() ?: LAContext()

    private fun isPasscodeSet(): Boolean =
        passcodeSetChecker?.invoke()
            ?: getLAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, null)

    private fun isBiometryEnrolled(): Boolean =
        biometryEnrolledChecker?.invoke()
            ?: getLAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, null)

    private fun getDomainState(): String? {
        domainStateProvider?.invoke()?.let { return it }
        val context = getLAContext()
        val data = context.evaluatedPolicyDomainState ?: return null
        return data.base64EncodedStringWithOptions(0u)
    }

    override fun haCredenziali(): Boolean {
        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(ACCOUNT_PROTECTED_CREDENTIALS as NSString)

        return try {
            memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                        Pair(kSecAttrAccount, accountCf),
                        Pair(kSecMatchLimit, kSecMatchLimitOne),
                    )
                )
                try {
                    val status = SecItemCopyMatching(dict, null)
                    status == errSecSuccess
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
            if (accountCf != null) CFBridgingRelease(accountCf)
        }
    }

    override fun leggiProfiloSalvataggio(): Pair<String, String>? {
        val account = sessionStore?.leggiAccount() ?: return null
        return Pair(account.codiceScuola, account.username)
    }

    override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> {
        if (!isPasscodeSet()) {
            return AuthOutcome.NotAvailable
        }

        val jsonStr = json.encodeToString(credenziali)
        val nsData = (jsonStr as NSString).dataUsingEncoding(NSUTF8StringEncoding)
            ?: return AuthOutcome.NotAvailable

        // First remove any existing item
        deleteProtectedItem()

        val accessControl = SecAccessControlCreateWithFlags(
            kCFAllocatorDefault,
            kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly,
            kSecAccessControlUserPresence,
            null
        ) ?: return AuthOutcome.NotAvailable

        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(ACCOUNT_PROTECTED_CREDENTIALS as NSString)
        val dataCf = CFBridgingRetain(nsData)

        val status = try {
            memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                        Pair(kSecAttrAccount, accountCf),
                        Pair(kSecAttrAccessControl, accessControl),
                        Pair(kSecValueData, dataCf),
                    )
                )
                try {
                    SecItemAdd(dict, null)
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
            if (accountCf != null) CFBridgingRelease(accountCf)
            if (dataCf != null) CFBridgingRelease(dataCf)
            CFRelease(accessControl)
        }

        if (status == errSecSuccess) {
            val bioEnrolled = isBiometryEnrolled()
            val domainState = if (bioEnrolled) getDomainState() else null
            val mode = if (bioEnrolled) IosKeyInvalidationPolicy.MODE_BIOMETRY else IosKeyInvalidationPolicy.MODE_PASSCODE_ONLY

            sessionStore?.salvaQuickUnlock(
                enrolledQuickUnlock = true,
                enrolledMode = mode,
                enrolledDomainState = domainState,
            )
            sessionStore?.salvaAccount(credenziali.codiceScuola, credenziali.username)

            return AuthOutcome.Success(Unit)
        }

        return AuthOutcome.NotAvailable
    }

    override suspend fun leggi(): AuthOutcome<CredenzialiArgo> {
        val enrollment = sessionStore?.leggiQuickUnlock()
            ?: QuickUnlockEnrollment(enrolledQuickUnlock = false)

        val isPasscode = isPasscodeSet()
        val isBio = isBiometryEnrolled()
        val currentDomain = getDomainState()

        val preDecision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = enrollment.enrolledQuickUnlock,
            enrolledMode = enrollment.enrolledMode,
            enrolledDomainState = enrollment.enrolledDomainState,
            isPasscodeSet = isPasscode,
            isBiometryEnrolled = isBio,
            currentDomainState = currentDomain,
        )

        when (preDecision.action) {
            InvalidationAction.DELETE_ITEM -> {
                deleteProtectedItem()
                sessionStore?.salvaQuickUnlock(enrolledQuickUnlock = false, enrolledMode = null, enrolledDomainState = null)
                return AuthOutcome.KeyInvalidated
            }
            InvalidationAction.ABORT -> {
                return preDecision.outcome ?: AuthOutcome.NotAvailable
            }
            InvalidationAction.KEEP_ITEM -> {
                return preDecision.outcome ?: AuthOutcome.Cancelled
            }
            InvalidationAction.PROCEED -> {
                // Continue to Keychain query
            }
        }

        val context = getLAContext()
        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(ACCOUNT_PROTECTED_CREDENTIALS as NSString)
        val contextCf = CFBridgingRetain(context)

        return try {
            memScoped {
                val dict = createCfDictionary(
                    listOf(
                        Pair(kSecClass, kSecClassGenericPassword),
                        Pair(kSecAttrService, serviceCf),
                        Pair(kSecAttrAccount, accountCf),
                        Pair(kSecMatchLimit, kSecMatchLimitOne),
                        Pair(kSecReturnData, kCFBooleanTrue),
                        Pair(kSecUseAuthenticationContext, contextCf),
                    )
                )
                try {
                    val result = alloc<CFTypeRefVar>()
                    val status = SecItemCopyMatching(dict, result.ptr)

                    if (status == errSecSuccess && result.value != null) {
                        val nsData = CFBridgingRelease(result.value) as? NSData
                        if (nsData != null) {
                            val jsonStr = NSString.create(data = nsData, encoding = NSUTF8StringEncoding) as? String
                            if (jsonStr != null) {
                                val credenziali = json.decodeFromString<CredenzialiArgo>(jsonStr)
                                AuthOutcome.Success(credenziali)
                            } else {
                                AuthOutcome.KeyInvalidated
                            }
                        } else {
                            AuthOutcome.KeyInvalidated
                        }
                    } else {
                        val postDecision = IosKeyInvalidationPolicy.evaluatePostQuery(
                            status = status,
                            enrolledQuickUnlock = enrollment.enrolledQuickUnlock,
                        )

                        when (postDecision.action) {
                            InvalidationAction.DELETE_ITEM -> {
                                deleteProtectedItem()
                                sessionStore?.salvaQuickUnlock(enrolledQuickUnlock = false, enrolledMode = null, enrolledDomainState = null)
                                AuthOutcome.KeyInvalidated
                            }
                            InvalidationAction.KEEP_ITEM -> {
                                postDecision.outcome ?: AuthOutcome.Cancelled
                            }
                            InvalidationAction.ABORT -> {
                                postDecision.outcome ?: AuthOutcome.NotAvailable
                            }
                            InvalidationAction.PROCEED -> {
                                AuthOutcome.Cancelled
                            }
                        }
                    }
                } finally {
                    if (dict != null) CFRelease(dict)
                }
            }
        } finally {
            if (serviceCf != null) CFBridgingRelease(serviceCf)
            if (accountCf != null) CFBridgingRelease(accountCf)
            if (contextCf != null) CFBridgingRelease(contextCf)
        }
    }

    private fun deleteProtectedItem() {
        val serviceCf = CFBridgingRetain(serviceName as NSString)
        val accountCf = CFBridgingRetain(ACCOUNT_PROTECTED_CREDENTIALS as NSString)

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

    override fun cancella() {
        deleteProtectedItem()
        sessionStore?.salvaQuickUnlock(enrolledQuickUnlock = false, enrolledMode = null, enrolledDomainState = null)
    }
}
