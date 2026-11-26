package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.TipoAlert

object DerivazioneAlert {

    const val CHIAVE_ERRORE_SINCRO = "ERRORE_SINCRO"
    const val CHIAVE_SESSIONE = "SESSIONE_SCADUTA"

    fun daSnapshot(snap: SnapshotSincronizzazione, snapPrecedente: List<Alert>, now: Long): List<Alert> {
        val compitiMap = snap.compiti.associateBy { it.chiave }
        val precedentiMap = snapPrecedente.associateBy { it.chiave }
        val result = mutableListOf<Alert>()

        for (chiave in snap.scadenzeMancanti) {
            val compito = compitiMap[chiave]
            val esistente = precedentiMap[chiave]
            if (esistente != null && esistente.tipo == TipoAlert.COMPITO_SENZA_SCADENZA && esistente.risoltoIl == null) {
                result += esistente
            } else {
                result += Alert(
                    chiave = chiave,
                    tipo = TipoAlert.COMPITO_SENZA_SCADENZA,
                    materia = compito?.materia.orEmpty(),
                    docente = compito?.docente.orEmpty(),
                    dataLezione = compito?.dataAssegnazione.orEmpty(),
                    testo = compito?.testo.orEmpty(),
                    sorteggiatoIl = now,
                    risoltoIl = null,
                    letto = false,
                )
            }
        }

        for (alert in snapPrecedente) {
            if (alert.chiave in snap.scadenzeMancanti) continue
            if (alert.risoltoIl == null) {
                result += alert.copy(risoltoIl = now)
            } else {
                result += alert
            }
        }

        return result
    }

    fun daErrore(errore: DidupError, attivi: List<Alert>, now: Long): List<Alert> {
        val (chiave, tipo, testo) = when (errore) {
            is DidupError.SessioneScaduta -> Triple(
                CHIAVE_SESSIONE,
                TipoAlert.SESSIONE_SCADUTA,
                "Sessione scaduta",
            )
            is DidupError.Credenziali -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                "Credenziali non valide",
            )
            is DidupError.FlussoCambiato -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                "Flusso di autenticazione modificato",
            )
            is DidupError.TroppeRichieste -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                if (errore.retryAfterSecondi != null) "Troppe richieste, riprova fra ${errore.retryAfterSecondi} secondi"
                else "Troppe richieste, riprova più tardi",
            )
            is DidupError.VersioneObsoleta -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                "Versione dell'applicazione obsoleta",
            )
            is DidupError.ReteAssente -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                "Connessione di rete assente",
            )
            is DidupError.SchemaDrift -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                "Formato dei dati scolastici modificato",
            )
            is DidupError.Altro -> Triple(
                CHIAVE_ERRORE_SINCRO,
                TipoAlert.ERRORE_SINCRO,
                if (errore.httpStatus != null) "Errore di sincronizzazione imprevisto (HTTP ${errore.httpStatus})"
                else "Errore di sincronizzazione imprevisto",
            )
        }

        val nuovoAlert = Alert(
            chiave = chiave,
            tipo = tipo,
            materia = "",
            docente = "",
            dataLezione = "",
            testo = testo,
            sorteggiatoIl = now,
            risoltoIl = null,
            letto = false,
        )

        val preservati = attivi.filter { it.chiave != chiave }
        return preservati + nuovoAlert
    }
}
