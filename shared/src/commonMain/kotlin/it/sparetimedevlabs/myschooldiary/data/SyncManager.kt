package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.AccountDemo
import it.sparetimedevlabs.myschooldiary.didup.DiDUPClient
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.didup.FornitoreVersioneArgo
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock

class SyncManager(
    private val sessionStore: SessionStore,
    private val client: DiDUPClient,
    private val parser: (String) -> SnapshotSincronizzazione,
    private val repository: DiarioRepository,
    private val versioni: FornitoreVersioneArgo,
    private val scambioToken: ScambioToken? = null,
    private val alunni: GestoreAlunni? = null,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : Sincronizzatore {

    override suspend fun sincronizza(): EsitoSincronizzazione {
        val now = clock()
        var sessione = sessionStore.leggiSessione()
            ?: return gestisciFallimento(DidupError.SessioneScaduta, now)

        var rinnovatoInQuestoCiclo = false
        if (sessione.scadeIl <= now) {
            val refreshToken = sessione.refreshToken
            if (!refreshToken.isNullOrBlank() && scambioToken != null) {
                try {
                    val rinnovata = scambioToken.rinnova(refreshToken, sessione.scope)
                    sessionStore.salvaSessione(rinnovata)
                    sessione = rinnovata
                    rinnovatoInQuestoCiclo = true
                } catch (e: DidupError) {
                    return gestisciFallimento(e, now)
                } catch (_: Exception) {
                    return gestisciFallimento(DidupError.Altro(null), now)
                }
            }
        }

        val body = try {
            scaricaDashboard(sessione)
        } catch (e: DidupError.SessioneScaduta) {
            val refreshToken = sessione.refreshToken
            if (!rinnovatoInQuestoCiclo && !refreshToken.isNullOrBlank() && scambioToken != null) {
                try {
                    val rinnovata = scambioToken.rinnova(refreshToken, sessione.scope)
                    sessionStore.salvaSessione(rinnovata)
                    sessione = rinnovata
                    try {
                        scaricaDashboard(rinnovata)
                    } catch (e2: DidupError) {
                        return gestisciFallimento(e2, now)
                    } catch (_: Exception) {
                        return gestisciFallimento(DidupError.Altro(null), now)
                    }
                } catch (eRefresh: DidupError) {
                    return gestisciFallimento(eRefresh, now)
                } catch (_: Exception) {
                    return gestisciFallimento(DidupError.Altro(null), now)
                }
            } else {
                return gestisciFallimento(e, now)
            }
        } catch (e: DidupError) {
            return gestisciFallimento(e, now)
        } catch (_: Exception) {
            return gestisciFallimento(DidupError.Altro(null), now)
        }

        val snap = try {
            parser(body.testo)
        } catch (e: DidupError) {
            return gestisciFallimento(e, now)
        } catch (e: Exception) {
            return gestisciFallimento(
                DidupError.SchemaDrift(e.message ?: "errore di parsing", emptyList()),
                now,
            )
        }

        // L'alunno attivo può cambiare mentre il download è in corso: non scrivere dati nella partizione sbagliata.
        if (alunni != null && alunni.alunnoAttivoId.value != body.alunnoId) {
            return EsitoSincronizzazione.Fallito(DidupError.Altro(null))
        }

        val esitoApplicazione = repository.applicaSnapshot(snap)
        if (esitoApplicazione is EsitoApplicazione.Rifiutato) {
            return gestisciFallimento(
                DidupError.SchemaDrift("snapshot vuoto rifiutato su store popolato", emptyList()),
                now,
            )
        }

        val precedenti = repository.alertAttivi().first()
        val alertDerivati = DerivazioneAlert.daSnapshot(snap, precedenti, now)
        repository.salvaAlerts(alertDerivati)

        val versioneUsata = try {
            versioni.versionePerHeader()
        } catch (_: Exception) {
            ""
        }

        val meta = SyncMeta(
            ultimoTentativo = now,
            ultimoSuccesso = now,
            ultimoErrore = null,
            versioneClientArgo = versioneUsata,
        )
        repository.aggiornaMeta(meta)

        return EsitoSincronizzazione.Ok(snap, versioneUsata)
    }

    private class DashboardAlunno(val alunnoId: String?, val testo: String)

    private suspend fun scaricaDashboard(sessione: SessioneToken): DashboardAlunno {
        val profili = client.fetchProfiliAlunni(sessione)
        alunni?.aggiornaDisponibili(profili)
        val attivo = alunni?.alunnoAttivoId?.value.orEmpty()
        val profilo = profili.firstOrNull { it.alunnoId == attivo }
            ?: profili.singleOrNull()?.also { alunni?.seleziona(it.alunnoId) }
            ?: (if (alunni == null) profili.first() else null)
            ?: throw DidupError.SchemaDrift("Nessun alunno attivo selezionato", emptyList())

        if (AccountDemo.isDemoToken(sessione.accessToken)) {
            val orarioAttuale = repository.orarioSettimana().first()
            if (orarioAttuale.isEmpty()) {
                val orarioDemo = if (profilo.alunnoId == AccountDemo.ID_GIULIA) {
                    AccountDemo.ORARIO_GIULIA
                } else {
                    AccountDemo.ORARIO_MARCO
                }
                repository.sovrascriviOrario(orarioDemo)
            }
        }

        return DashboardAlunno(
            alunnoId = if (alunni != null) profilo.alunnoId else null,
            testo = client.fetchDashboard(sessione, profilo),
        )
    }

    private suspend fun gestisciFallimento(
        errore: DidupError,
        now: Long,
    ): EsitoSincronizzazione {
        val metaEsistente = repository.meta().first()
        val meta = SyncMeta(
            ultimoTentativo = now,
            ultimoSuccesso = metaEsistente?.ultimoSuccesso,
            ultimoErrore = errore.message ?: errore::class.simpleName,
            versioneClientArgo = "",
        )
        repository.aggiornaMeta(meta)

        val attivi = repository.alertAttivi().first()
        val alertDerivati = DerivazioneAlert.daErrore(errore, attivi, now)
        repository.salvaAlerts(alertDerivati)

        return EsitoSincronizzazione.Fallito(errore)
    }
}
