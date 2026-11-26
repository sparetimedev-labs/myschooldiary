package it.sparetimedevlabs.myschooldiary

import kotlin.test.Test
import kotlin.test.assertNotNull

class MainActivityUnitTest {

    @Test
    fun testMainActivityClassLoads() {
        assertNotNull(MainActivity::class.java)
    }
}
