package it.sparetimedevlabs.myschooldiary.di

import it.sparetimedevlabs.myschooldiary.data.DiarioDatabase
import it.sparetimedevlabs.myschooldiary.data.diario.AlertDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoEditDao
import it.sparetimedevlabs.myschooldiary.data.diario.OrarioDao
import it.sparetimedevlabs.myschooldiary.data.diario.ProfiloMateriaDao
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoEdit
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoRisolto
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.StatoFattoDao
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMetaDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

expect fun createFakeDiarioDatabase(): DiarioDatabase

internal class FakeCompitoDao : CompitoDao() {
    override fun righePerData(alunnoId: String, data: String): Flow<List<RigaCompito>> = flowOf(emptyList())
    override fun righeIntervallo(alunnoId: String, da: String, a: String): Flow<List<RigaCompito>> = flowOf(emptyList())
    override fun compitiRisoltiPerData(alunnoId: String, data: String): Flow<List<RigaCompitoRisolto>> = flowOf(emptyList())
    override fun compitiRisoltiIntervallo(alunnoId: String, da: String, a: String): Flow<List<RigaCompitoRisolto>> = flowOf(emptyList())
    override suspend fun trovaPerChiave(alunnoId: String, chiave: String): RigaCompito? = null
    override suspend fun tuttiCompitiCustom(alunnoId: String): List<RigaCompito> = emptyList()
    override suspend fun upsertCompiti(compiti: List<RigaCompito>) {}
    override suspend fun upsertCompito(compito: RigaCompito) {}
    override suspend fun aggiornaDataConsegnaCustom(alunnoId: String, chiave: String, nuovaData: String) {}
    override suspend fun eliminaCompitoCustom(alunnoId: String, chiave: String) {}
    override suspend fun eliminaCompitiAssenti(alunnoId: String, chiavi: List<String>) {}
    override suspend fun contaCompiti(alunnoId: String): Int = 0
    override suspend fun contaCompitiSincronizzati(alunnoId: String): Int = 0
}

internal class FakeCompitoEditDao : CompitoEditDao {
    override suspend fun trovaPerChiave(alunnoId: String, chiave: String): RigaCompitoEdit? = null
    override suspend fun tuttiEdit(alunnoId: String): List<RigaCompitoEdit> = emptyList()
    override suspend fun upsertEdit(edit: RigaCompitoEdit) {}
    override suspend fun upsertEdits(edits: List<RigaCompitoEdit>) {}
    override suspend fun eliminaEdit(alunnoId: String, chiave: String) {}
    override suspend fun eliminaEditOrfani(alunnoId: String) {}
}

internal class FakeProfiloMateriaDao : ProfiloMateriaDao() {
    override fun righeProfili(alunnoId: String): Flow<List<RigaProfiloMateria>> = flowOf(emptyList())
    override suspend fun tuttiProfili(alunnoId: String): List<RigaProfiloMateria> = emptyList()
    override suspend fun upsertProfilo(profilo: RigaProfiloMateria) {}
}

internal class FakeStatoFattoDao : StatoFattoDao() {
    override fun righeStati(alunnoId: String, chiavi: Set<String>): Flow<List<RigaStatoFatto>> = flowOf(emptyList())
    override suspend fun tuttiStati(alunnoId: String): List<RigaStatoFatto> = emptyList()
    override suspend fun upsertStati(stati: List<RigaStatoFatto>) {}
    override suspend fun upsertStato(stato: RigaStatoFatto) {}
    override suspend fun eliminaStato(alunnoId: String, chiave: String) {}
    override suspend fun eliminaStatiOrfani(alunnoId: String) {}
}

internal class FakeAlertDao : AlertDao() {
    override fun righeAttive(alunnoId: String): Flow<List<RigaAlert>> = flowOf(emptyList())
    override fun righeRisolute(alunnoId: String): Flow<List<RigaAlert>> = flowOf(emptyList())
    override suspend fun segnaLetto(alunnoId: String, chiave: String) {}
    override suspend fun upsertAlert(riga: RigaAlert) {}
}

internal class FakeSyncMetaDao : SyncMetaDao() {
    override fun osservaMeta(alunnoId: String): Flow<SyncMeta?> = flowOf(null)
    override suspend fun upsertMeta(meta: SyncMeta) {}
}

internal class FakeOrarioDao : OrarioDao {
    override fun orarioSettimana(alunnoId: String): Flow<List<RigaOrario>> = flowOf(emptyList())
    override suspend fun upsertMateria(riga: RigaOrario) {}
    override suspend fun upsertMaterie(righe: List<RigaOrario>) {}
    override suspend fun eliminaMateria(alunnoId: String, giorno: Int, slot: Int) {}
    override suspend fun svuotaOrario(alunnoId: String) {}
}
