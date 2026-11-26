package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario

interface PlatformFileGateway {
    suspend fun esportaBackup(json: String, nomeFilePredefinito: String = "myschooldiary_backup.json"): Boolean
    suspend fun importaBackup(): String?
    suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String = NOME_FILE_ORARIO): Boolean
    suspend fun leggiTestoDaUri(uriString: String): String?

    companion object {
        const val NOME_FILE_ORARIO = "orario_scolastico.mydiary"
    }
}
