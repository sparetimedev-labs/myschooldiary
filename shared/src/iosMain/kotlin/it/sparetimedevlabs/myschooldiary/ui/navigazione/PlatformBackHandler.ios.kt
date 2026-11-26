package it.sparetimedevlabs.myschooldiary.ui.navigazione

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Su iOS la navigazione a ritroso è controllata sia dai comandi pixel-art in-app
    // (es. pulsanti CHIUDI/INDIETRO), sia da eventuali gesture dedicate.
}
