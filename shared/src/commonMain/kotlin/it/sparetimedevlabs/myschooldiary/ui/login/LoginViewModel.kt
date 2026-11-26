package it.sparetimedevlabs.myschooldiary.ui.login

import it.sparetimedevlabs.myschooldiary.data.GestoreAlunni
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.didup.CatenaSso
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.didup.Pkce
import it.sparetimedevlabs.myschooldiary.didup.ProfiloAlunno
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.security.AuthOutcome
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface LoginUiState {
    data object Iniziale : LoginUiState
    data class InCorso(val codiceScuola: String, val username: String) : LoginUiState
    data class Errore(val codiceScuola: String, val username: String, val messaggio: String) : LoginUiState
    data class Riuscito(val primoAccesso: Boolean) : LoginUiState
    data class SelezioneAlunno(val profili: List<ProfiloAlunno>, val primoAccesso: Boolean) : LoginUiState
}

class LoginViewModel(
    private val secretStore: SecretStore,
    private val sessionStore: SessionStore,
    private val syncManager: Sincronizzatore,
    private val catenaSso: CatenaSso,
    private val scambioToken: ScambioToken,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val alunni: GestoreAlunni? = null,
    private val elencoProfili: (suspend (SessioneToken) -> List<ProfiloAlunno>)? = null
) : ViewModel(dispatcher) {

    private val _stato = MutableStateFlow<LoginUiState>(LoginUiState.Iniziale)
    val stato: StateFlow<LoginUiState> = _stato.asStateFlow()

    private val _codiceScuola = MutableStateFlow("")
    val codiceScuola: StateFlow<String> = _codiceScuola.asStateFlow()

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _haCredenzialiSalvate = MutableStateFlow(false)
    val haCredenzialiSalvate: StateFlow<Boolean> = _haCredenzialiSalvate.asStateFlow()

    init {
        verificaCredenzialiSalvate()
    }

    fun verificaCredenzialiSalvate() {
        viewModelScope.launch(dispatcher) {
            val haCredenziali = secretStore.haCredenziali()
            _haCredenzialiSalvate.value = haCredenziali
            if (_codiceScuola.value.isBlank() && _username.value.isBlank()) {
                val profilo = secretStore.leggiProfiloSalvataggio()
                if (profilo != null) {
                    _codiceScuola.value = profilo.first
                    _username.value = profilo.second
                }
            }
        }
    }

    fun aggiornaCodiceScuola(v: String) {
        _codiceScuola.value = v
    }

    fun aggiornaUsername(v: String) {
        _username.value = v
    }

    fun aggiornaPassword(v: String) {
        _password.value = v
    }

    fun accedi() {
        val schoolCode = _codiceScuola.value.trim()
        val user = _username.value.trim()
        val pass = _password.value
        if (schoolCode.isBlank() || user.isBlank() || pass.isBlank()) return

        _stato.value = LoginUiState.InCorso(schoolCode, user)
        viewModelScope.launch(dispatcher) {
            try {
                val verifier = Pkce.nuovoVerifier()
                val state = Pkce.nuovoState()
                val credenziali = CredenzialiArgo(schoolCode, user, pass)
                val code = catenaSso.ottieniCode(credenziali, verifier, state)
                val sessione = scambioToken.scambia(code, verifier)

                val primoAccesso = !secretStore.haCredenziali()
                secretStore.salva(credenziali)
                _haCredenzialiSalvate.value = true
                sessionStore.salvaSessione(sessione)

                _password.value = ""
                completaAccesso(sessione, primoAccesso)
            } catch (e: DidupError.Credenziali) {
                _password.value = ""
                _stato.value = LoginUiState.Errore(schoolCode, user, "Credenziali non valide")
            } catch (e: DidupError.ReteAssente) {
                _password.value = ""
                _stato.value = LoginUiState.Errore(schoolCode, user, "Connessione di rete assente")
            } catch (e: DidupError) {
                _password.value = ""
                _stato.value = LoginUiState.Errore(schoolCode, user, e.message ?: "Errore di accesso Argo")
            } catch (e: Exception) {
                _password.value = ""
                _stato.value = LoginUiState.Errore(schoolCode, user, e.message ?: "Errore imprevisto durante l'accesso")
            }
        }
    }

    /**
     * Risolve l'alunno attivo dopo l'autenticazione: con un solo alunno (o con l'alunno salvato ancora
     * presente) completa subito, altrimenti emette [LoginUiState.SelezioneAlunno].
     */
    private suspend fun completaAccesso(sessione: SessioneToken, primoAccesso: Boolean) {
        val gestore = alunni
        val elenco = elencoProfili
        if (gestore != null && elenco != null) {
            val profili = elenco(sessione)
            gestore.aggiornaDisponibili(profili)
            val attivo = gestore.alunnoAttivoId.value
            when {
                profili.size == 1 -> gestore.seleziona(profili.single().alunnoId)
                profili.any { it.alunnoId == attivo } -> Unit
                else -> {
                    _stato.value = LoginUiState.SelezioneAlunno(profili, primoAccesso)
                    return
                }
            }
        }
        syncManager.sincronizza()
        _stato.value = LoginUiState.Riuscito(primoAccesso)
    }

    /** Conferma la scelta dell'alunno dal dialog, sincronizza e completa l'accesso. */
    fun selezionaAlunno(alunnoId: String) {
        val corrente = _stato.value as? LoginUiState.SelezioneAlunno ?: return
        if (corrente.profili.none { it.alunnoId == alunnoId }) return
        alunni?.seleziona(alunnoId)
        viewModelScope.launch(dispatcher) {
            syncManager.sincronizza()
            _stato.value = LoginUiState.Riuscito(corrente.primoAccesso)
        }
    }

    fun annullaSelezioneAlunno() {
        if (_stato.value is LoginUiState.SelezioneAlunno) _stato.value = LoginUiState.Iniziale
    }

    /** Consuma l'evento [LoginUiState.Riuscito], riportando lo stato a [LoginUiState.Iniziale]. */
    fun consumaStatoRiuscito() {
        if (_stato.value is LoginUiState.Riuscito) {
            _stato.value = LoginUiState.Iniziale
        }
    }

    /** Riporta forzatamente lo stato UI a [LoginUiState.Iniziale]. */
    fun resetStato() {
        _stato.value = LoginUiState.Iniziale
    }

    /** Prepara l'accesso al tap del banner offline azzerando stati terminali residui. */
    fun preparaAccessoDaBanner() {
        if (_stato.value is LoginUiState.Riuscito) {
            _stato.value = LoginUiState.Iniziale
        }
    }

    /** Ripristina lo stato di login all'uscita/disconnessione dell'account. */
    fun resetPerLogout() {
        _stato.value = LoginUiState.Iniziale
        _codiceScuola.value = ""
        _username.value = ""
        _password.value = ""
        _haCredenzialiSalvate.value = false
    }

    fun accediConCredenzialiSalvate() {
        viewModelScope.launch(dispatcher) {
            when (val outcome = secretStore.leggi()) {
                is AuthOutcome.Success -> {
                    val credenziali = outcome.value
                    _stato.value = LoginUiState.InCorso(credenziali.codiceScuola, credenziali.username)
                    try {
                        val verifier = Pkce.nuovoVerifier()
                        val state = Pkce.nuovoState()
                        val code = catenaSso.ottieniCode(credenziali, verifier, state)
                        val sessione = scambioToken.scambia(code, verifier)

                        sessionStore.salvaSessione(sessione)
                        completaAccesso(sessione, primoAccesso = false)
                    } catch (e: DidupError.Credenziali) {
                        secretStore.cancella()
                        _haCredenzialiSalvate.value = false
                        _stato.value = LoginUiState.Errore(credenziali.codiceScuola, credenziali.username, "Credenziali non valide")
                    } catch (e: DidupError.ReteAssente) {
                        _stato.value = LoginUiState.Errore(credenziali.codiceScuola, credenziali.username, "Connessione di rete assente")
                    } catch (e: DidupError) {
                        _stato.value = LoginUiState.Errore(credenziali.codiceScuola, credenziali.username, e.message ?: "Errore di accesso Argo")
                    } catch (e: Exception) {
                        _stato.value = LoginUiState.Errore(credenziali.codiceScuola, credenziali.username, e.message ?: "Errore imprevisto durante l'accesso")
                    }
                }
                is AuthOutcome.Cancelled -> {
                    _stato.value = LoginUiState.Errore(
                        _codiceScuola.value,
                        _username.value,
                        "Accesso biometrico annullato"
                    )
                }
                is AuthOutcome.LockedOut -> {
                    _stato.value = LoginUiState.Errore(
                        _codiceScuola.value,
                        _username.value,
                        "Sblocco biometrico temporaneamente bloccato. Usa la password."
                    )
                }
                is AuthOutcome.NotAvailable -> {
                    _haCredenzialiSalvate.value = false
                    _stato.value = LoginUiState.Errore(
                        _codiceScuola.value,
                        _username.value,
                        "Sblocco biometrico o credenziale del dispositivo non disponibile"
                    )
                }
                is AuthOutcome.KeyInvalidated -> {
                    secretStore.cancella()
                    _haCredenzialiSalvate.value = false
                    _password.value = ""
                    _stato.value = LoginUiState.Errore(
                        _codiceScuola.value,
                        _username.value,
                        "Dati biometrici modificati. Effettua l'accesso inserendo la password."
                    )
                }
            }
        }
    }
}
