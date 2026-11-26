package it.sparetimedevlabs.myschooldiary.ui.navigazione

import androidx.compose.runtime.Composable

/**
 * Gestore del tasto/gesto di back di piattaforma:
 * - Su Android: delega ad androidx.activity.compose.BackHandler(enabled, onBack).
 * - Su iOS: abilita la navigazione gesture e i controlli in-app pixel art.
 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
