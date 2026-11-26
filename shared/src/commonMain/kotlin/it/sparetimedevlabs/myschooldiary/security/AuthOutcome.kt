package it.sparetimedevlabs.myschooldiary.security

sealed interface AuthOutcome<out T> {
    data class Success<T>(val value: T) : AuthOutcome<T>
    data object Cancelled : AuthOutcome<Nothing>
    data object LockedOut : AuthOutcome<Nothing>
    data object NotAvailable : AuthOutcome<Nothing>
    data object KeyInvalidated : AuthOutcome<Nothing>
}
