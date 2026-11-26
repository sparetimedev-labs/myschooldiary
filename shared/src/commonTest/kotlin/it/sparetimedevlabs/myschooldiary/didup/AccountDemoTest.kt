package it.sparetimedevlabs.myschooldiary.didup

import it.sparetimedevlabs.myschooldiary.didup.DashboardParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AccountDemoTest {

    @Test
    fun isDemo_riconosceCodiceScuolaDemo() {
        assertTrue(AccountDemo.isDemo("DEMO"))
        assertTrue(AccountDemo.isDemo("demo"))
        assertTrue(AccountDemo.isDemo(" Demo "))
        assertTrue(!AccountDemo.isDemo("SG12345"))
        assertTrue(!AccountDemo.isDemo(null))
    }

    @Test
    fun profili_esponeDueAlunni() {
        val profili = AccountDemo.PROFILI
        assertEquals(2, profili.size)
        assertEquals(AccountDemo.ID_MARCO, profili[0].alunnoId)
        assertEquals("Marco Rossi", profili[0].nominativo)
        assertEquals(AccountDemo.ID_GIULIA, profili[1].alunnoId)
        assertEquals("Giulia Rossi", profili[1].nominativo)
    }

    @Test
    fun payloadDashboard_validoPerEntrambiGliAlunni() {
        val jsonMarco = AccountDemo.payloadDashboardPer(AccountDemo.ID_MARCO)
        val snapMarco = DashboardParser.parse(jsonMarco)
        assertTrue(snapMarco.compiti.isNotEmpty())
        assertTrue(snapMarco.materie.any { it.materia.contains("Matematica") })

        val jsonGiulia = AccountDemo.payloadDashboardPer(AccountDemo.ID_GIULIA)
        val snapGiulia = DashboardParser.parse(jsonGiulia)
        assertTrue(snapGiulia.compiti.isNotEmpty())
        assertTrue(snapGiulia.materie.any { it.materia.contains("Inglese") })
    }
}
