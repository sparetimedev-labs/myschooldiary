package it.sparetimedevlabs.myschooldiary.data

/** Fixture JSON legacy (prodotte dalle versioni precedenti dell'app, prive di `alunnoId`). */
object FixtureJsonLegacy {
    const val BACKUP_V2 = """
{
  "version": 2,
  "exportedAt": "2026-05-01T10:00:00Z",
  "statoFatto": [ { "chiave": "k1", "fatto": true, "marcatoIl": 1000 } ],
  "profiloMateria": [ { "pkMateria": "101", "materia": "Matematica", "icona": null, "colore": 5 } ],
  "orario": [ { "giorno": 1, "slot": 1, "materia": "Matematica" } ]
}
"""

    const val BACKUP_V1_SENZA_ORARIO = """
{
  "version": 1,
  "exportedAt": "2025-01-01T10:00:00Z",
  "statoFatto": [],
  "profiloMateria": []
}
"""

    const val ORARIO_V1 = """
{ "versione": 1, "orario": [ { "giorno": 2, "slot": 1, "materia": "Storia" } ] }
"""

    const val ORARIO_SOLO_VERSION = """
{ "version": 1, "orario": [ { "giorno": 2, "slot": 1, "materia": "Storia" } ] }
"""
}
