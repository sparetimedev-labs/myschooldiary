package it.sparetimedevlabs.myschooldiary.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.view.Display
import androidx.room.useWriterConnection
import androidx.sqlite.execSQL
import it.sparetimedevlabs.myschooldiary.data.diario.ALUNNO_PREDEFINITO
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoEdit
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

open class TestDatabaseContext(private val baseDir: File) : Context() {
    override fun getApplicationContext(): Context = this
    override fun getDatabasePath(name: String): File = if (File(name).isAbsolute) File(name) else File(baseDir, name)
    override fun getDir(name: String?, mode: Int): File = File(baseDir, name ?: "dir")

    override fun getAssets(): AssetManager = throw UnsupportedOperationException()
    override fun getResources(): Resources = throw UnsupportedOperationException()
    override fun getPackageManager(): PackageManager = throw UnsupportedOperationException()
    override fun getContentResolver(): ContentResolver = throw UnsupportedOperationException()
    override fun getMainLooper(): Looper = Looper.getMainLooper()
    override fun getTheme(): Resources.Theme = throw UnsupportedOperationException()
    override fun setTheme(resid: Int) {}
    override fun getClassLoader(): ClassLoader = javaClass.classLoader
    override fun getPackageName(): String = "it.sparetimedevlabs.myschooldiary"
    override fun getApplicationInfo(): ApplicationInfo = throw UnsupportedOperationException()
    override fun getPackageResourcePath(): String = throw UnsupportedOperationException()
    override fun getPackageCodePath(): String = throw UnsupportedOperationException()
    override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = throw UnsupportedOperationException()
    override fun moveSharedPreferencesFrom(sourceContext: Context?, name: String?): Boolean = false
    override fun deleteSharedPreferences(name: String?): Boolean = false
    override fun openFileInput(name: String?): FileInputStream = throw UnsupportedOperationException()
    override fun openFileOutput(name: String?, mode: Int): FileOutputStream = throw UnsupportedOperationException()
    override fun deleteFile(name: String?): Boolean = false
    override fun getFileStreamPath(name: String?): File = File(baseDir, name)
    override fun getDataDir(): File = baseDir
    override fun getFilesDir(): File = baseDir
    override fun getNoBackupFilesDir(): File = baseDir
    override fun getExternalFilesDir(type: String?): File? = null
    override fun getExternalFilesDirs(type: String?): Array<File> = emptyArray()
    override fun getObbDir(): File = baseDir
    override fun getObbDirs(): Array<File> = emptyArray()
    override fun getCacheDir(): File = baseDir
    override fun getCodeCacheDir(): File = baseDir
    override fun getExternalCacheDir(): File? = null
    override fun getExternalCacheDirs(): Array<File> = emptyArray()
    override fun getExternalMediaDirs(): Array<File> = emptyArray()
    override fun fileList(): Array<String> = emptyArray()
    override fun openOrCreateDatabase(name: String?, mode: Int, factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase = throw UnsupportedOperationException()
    override fun openOrCreateDatabase(name: String?, mode: Int, factory: SQLiteDatabase.CursorFactory?, errorHandler: DatabaseErrorHandler?): SQLiteDatabase = throw UnsupportedOperationException()
    override fun moveDatabaseFrom(sourceContext: Context?, name: String?): Boolean = false
    override fun deleteDatabase(name: String?): Boolean = false
    override fun databaseList(): Array<String> = emptyArray()
    override fun getWallpaper(): Drawable = throw UnsupportedOperationException()
    override fun peekWallpaper(): Drawable = throw UnsupportedOperationException()
    override fun getWallpaperDesiredMinimumWidth(): Int = 0
    override fun getWallpaperDesiredMinimumHeight(): Int = 0
    override fun setWallpaper(bitmap: Bitmap?) {}
    override fun setWallpaper(data: InputStream?) {}
    override fun clearWallpaper() {}
    override fun startActivity(intent: Intent?) {}
    override fun startActivity(intent: Intent?, options: Bundle?) {}
    override fun startActivities(intents: Array<out Intent>?) {}
    override fun startActivities(intents: Array<out Intent>?, options: Bundle?) {}
    override fun startIntentSender(intent: IntentSender?, fillInIntent: Intent?, flagsMask: Int, flagsValues: Int, extraFlags: Int) {}
    override fun startIntentSender(intent: IntentSender?, fillInIntent: Intent?, flagsMask: Int, flagsValues: Int, extraFlags: Int, options: Bundle?) {}
    override fun sendBroadcast(intent: Intent?) {}
    override fun sendBroadcast(intent: Intent?, receiverPermission: String?) {}
    override fun sendOrderedBroadcast(intent: Intent?, receiverPermission: String?) {}
    override fun sendOrderedBroadcast(intent: Intent, receiverPermission: String?, resultReceiver: BroadcastReceiver?, scheduler: Handler?, initialCode: Int, initialData: String?, initialExtras: Bundle?) {}
    override fun sendBroadcastAsUser(intent: Intent?, user: UserHandle?) {}
    override fun sendBroadcastAsUser(intent: Intent?, user: UserHandle?, receiverPermission: String?) {}
    override fun sendOrderedBroadcastAsUser(intent: Intent?, user: UserHandle?, receiverPermission: String?, resultReceiver: BroadcastReceiver?, scheduler: Handler?, initialCode: Int, initialData: String?, initialExtras: Bundle?) {}
    override fun sendStickyBroadcast(intent: Intent?) {}
    override fun sendStickyOrderedBroadcast(intent: Intent?, resultReceiver: BroadcastReceiver?, scheduler: Handler?, initialCode: Int, initialData: String?, initialExtras: Bundle?) {}
    override fun removeStickyBroadcast(intent: Intent?) {}
    override fun sendStickyBroadcastAsUser(intent: Intent?, user: UserHandle?) {}
    override fun sendStickyOrderedBroadcastAsUser(intent: Intent?, user: UserHandle?, resultReceiver: BroadcastReceiver?, scheduler: Handler?, initialCode: Int, initialData: String?, initialExtras: Bundle?) {}
    override fun removeStickyBroadcastAsUser(intent: Intent?, user: UserHandle?) {}
    override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?): Intent? = null
    override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?, flags: Int): Intent? = null
    override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?, broadcastPermission: String?, scheduler: Handler?): Intent? = null
    override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?, broadcastPermission: String?, scheduler: Handler?, flags: Int): Intent? = null
    override fun unregisterReceiver(receiver: BroadcastReceiver?) {}
    override fun startService(service: Intent?): ComponentName? = null
    override fun startForegroundService(service: Intent?): ComponentName? = null
    override fun stopService(service: Intent?): Boolean = false
    override fun bindService(service: Intent, conn: ServiceConnection, flags: Int): Boolean = false
    override fun unbindService(conn: ServiceConnection) {}
    override fun startInstrumentation(className: ComponentName, profileFile: String?, arguments: Bundle?): Boolean = false
    override fun getSystemService(name: String): Any? = null
    override fun getSystemServiceName(serviceClass: Class<*>): String? = null
    override fun checkPermission(permission: String, pid: Int, uid: Int): Int = 0
    override fun checkCallingPermission(permission: String): Int = 0
    override fun checkCallingOrSelfPermission(permission: String): Int = 0
    override fun checkSelfPermission(permission: String): Int = 0
    override fun enforcePermission(permission: String, pid: Int, uid: Int, message: String?) {}
    override fun enforceCallingPermission(permission: String, message: String?) {}
    override fun enforceCallingOrSelfPermission(permission: String, message: String?) {}
    override fun grantUriPermission(toPackage: String?, uri: Uri?, modeFlags: Int) {}
    override fun revokeUriPermission(uri: Uri?, modeFlags: Int) {}
    override fun revokeUriPermission(toPackage: String?, uri: Uri?, modeFlags: Int) {}
    override fun checkUriPermission(uri: Uri?, pid: Int, uid: Int, modeFlags: Int): Int = 0
    override fun checkCallingUriPermission(uri: Uri?, modeFlags: Int): Int = 0
    override fun checkCallingOrSelfUriPermission(uri: Uri?, modeFlags: Int): Int = 0
    override fun checkUriPermission(uri: Uri?, readPermission: String?, writePermission: String?, pid: Int, uid: Int, modeFlags: Int): Int = 0
    override fun enforceUriPermission(uri: Uri?, pid: Int, uid: Int, modeFlags: Int, message: String?) {}
    override fun enforceCallingUriPermission(uri: Uri?, modeFlags: Int, message: String?) {}
    override fun enforceCallingOrSelfUriPermission(uri: Uri?, modeFlags: Int, message: String?) {}
    override fun enforceUriPermission(uri: Uri?, readPermission: String?, writePermission: String?, pid: Int, uid: Int, modeFlags: Int, message: String?) {}
    override fun createPackageContext(packageName: String?, flags: Int): Context = this
    override fun createContextForSplit(splitName: String?): Context = this
    override fun createConfigurationContext(overrideConfiguration: Configuration): Context = this
    override fun createDisplayContext(display: Display): Context = this
    override fun createDeviceProtectedStorageContext(): Context = this
    override fun isDeviceProtectedStorage(): Boolean = false
}

class DiarioDatabaseTest {

    private lateinit var tempDir: File
    private lateinit var context: Context
    private lateinit var db: DiarioDatabase

    @BeforeTest
    fun setUp() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "myschooldiary_db_test_${System.nanoTime()}").apply { mkdirs() }
        context = TestDatabaseContext(tempDir)
        db = createAndroidDiarioDatabase(context)
    }

    @AfterTest
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun testAllEntitiesInsertAndQuery() = runBlocking {
        // 1. RigaCompito & CompitoDao
        val compito = RigaCompito(
            chiave = "c1",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Matematica",
            testo = "Esercizi pag 42",
            docente = "Prof Rossi"
        )
        db.compitoDao().upsertCompiti(listOf(compito))
        assertEquals(1, db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO))
        val compitiData = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-01").first()
        assertEquals(1, compitiData.size)
        assertEquals("c1", compitiData[0].chiave)
        assertEquals("Matematica", compitiData[0].materia)

        // 2. RigaStatoFatto & StatoFattoDao
        val statoFatto = RigaStatoFatto(
            chiave = "c1",
            fatto = true,
            marcatoIl = 123456789L
        )
        db.statoFattoDao().upsertStato(statoFatto)
        val stati = db.statoFattoDao().tuttiStati(ALUNNO_PREDEFINITO)
        assertEquals(1, stati.size)
        assertEquals(true, stati[0].fatto)
        val statiMap = db.statoFattoDao().statiFatto(ALUNNO_PREDEFINITO, setOf("c1")).first()
        assertEquals(true, statiMap["c1"])

        // 3. RigaProfiloMateria & ProfiloMateriaDao
        val profilo = RigaProfiloMateria(
            pkMateria = "M1",
            materia = "Matematica",
            icona = "matematica",
            colore = 0xFFFF7A86.toInt()
        )
        db.profiloMateriaDao().upsertProfilo(profilo)
        val profili = db.profiloMateriaDao().tuttiProfili(ALUNNO_PREDEFINITO)
        assertEquals(1, profili.size)
        assertEquals("Matematica", profili[0].materia)
        val profiliFlow = db.profiloMateriaDao().profili(ALUNNO_PREDEFINITO).first()
        assertEquals(1, profiliFlow.size)
        assertEquals("matematica", profiliFlow[0].icona)

        // 4. RigaAlert & AlertDao
        val alert = RigaAlert(
            chiave = "a1",
            tipo = TipoAlert.COMPITO_SENZA_SCADENZA,
            materia = "Fisica",
            docente = "Prof Bianchi",
            dataLezione = "2026-11-02",
            testo = "Verifica imminente",
            sorteggiatoIl = 1000L,
            risoltoIl = null,
            letto = 0
        )
        db.alertDao().upsertAlert(alert)
        val attivi = db.alertDao().attivi(ALUNNO_PREDEFINITO).first()
        assertEquals(1, attivi.size)
        assertEquals("a1", attivi[0].chiave)
        assertEquals(false, attivi[0].letto)

        db.alertDao().segnaLetto(ALUNNO_PREDEFINITO, "a1")
        val attiviAggiornati = db.alertDao().attivi(ALUNNO_PREDEFINITO).first()
        assertEquals(true, attiviAggiornati[0].letto)

        // 5. SyncMeta & SyncMetaDao
        val meta = SyncMeta(
            ultimoTentativo = 2000L,
            ultimoSuccesso = 2000L,
            ultimoErrore = null,
            versioneClientArgo = "3.2.0"
        )
        db.syncMetaDao().upsertMeta(meta)
        val metaOsservata = db.syncMetaDao().osservaMeta(ALUNNO_PREDEFINITO).first()
        assertNotNull(metaOsservata)
        assertEquals("3.2.0", metaOsservata.versioneClientArgo)

        // 6. RigaOrario & OrarioDao
        val slot = RigaOrario(
            giorno = 1,
            slot = 1,
            materia = "Inglese"
        )
        db.orarioDao().upsertMateria(slot)
        val orario = db.orarioDao().orarioSettimana(ALUNNO_PREDEFINITO).first()
        assertEquals(1, orario.size)
        assertEquals("Inglese", orario[0].materia)
        assertEquals(1, orario[0].giorno)
        assertEquals(1, orario[0].slot)
    }

    @Test
    fun testPersistenceAcrossDatabaseReopen() = runBlocking {
        val compito = RigaCompito(
            chiave = "persist_1",
            dataConsegna = "2026-11-05",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M2",
            materia = "Storia",
            testo = "Capitolo 5",
            docente = "Prof Verdi"
        )
        db.compitoDao().upsertCompiti(listOf(compito))
        assertEquals(1, db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO))

        // Close and reopen
        db.close()
        db = createAndroidDiarioDatabase(context)

        val compitiRiaperti = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-05").first()
        assertEquals(1, compitiRiaperti.size)
        assertEquals("persist_1", compitiRiaperti[0].chiave)
        assertEquals("Storia", compitiRiaperti[0].materia)
    }

    @Test
    fun testDestructiveDowngradeFallback() = runBlocking {
        val compito = RigaCompito(
            chiave = "c_old",
            dataConsegna = "2026-11-05",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Scienze",
            testo = "Vulcano",
            docente = "Prof Gialli"
        )
        db.compitoDao().upsertCompiti(listOf(compito))
        assertEquals(1, db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO))
        db.close()

        // Manually simulate a future schema version (e.g., version 99) in SQLite
        val driver = androidx.sqlite.driver.bundled.BundledSQLiteDriver()
        val dbPath = context.getDatabasePath("myschooldiary.db").absolutePath
        val conn = driver.open(dbPath)
        conn.execSQL("PRAGMA user_version = 99")
        conn.close()

        // Reopen database with version = 1. Destructive downgrade drops tables and recreates schema cleanly.
        db = createAndroidDiarioDatabase(context)
        val count = db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO)
        assertEquals(0, count)
    }

    @Test
    fun testCompitoEditPriorityOverCompito() = runBlocking {
        val compito = RigaCompito(
            chiave = "c_edit_1",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Geografia",
            testo = "Capitolo 2",
            docente = "Prof Verdi"
        )
        db.compitoDao().upsertCompiti(listOf(compito))

        // Prima dell'edit
        val compitiData1 = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-01").first()
        assertEquals(1, compitiData1.size)
        assertEquals("Capitolo 2", compitiData1[0].testo)
        assertEquals("2026-11-01", compitiData1[0].dataConsegna)
        assertFalse(compitiData1[0].modificato)
        assertNull(compitiData1[0].dataConsegnaOriginale)

        // Inserimento override in compito_edit: nuova data e nuovo testo
        val edit = RigaCompitoEdit(
            chiave = "c_edit_1",
            alunnoId = ALUNNO_PREDEFINITO,
            dataConsegna = "2026-11-03",
            testo = "Capitolo 3 con esercizi",
            modificatoIl = 5000L
        )
        db.compitoEditDao().upsertEdit(edit)

        // Sulla vecchia data non deve più apparire
        val compitiVecchiaData = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-01").first()
        assertTrue(compitiVecchiaData.isEmpty())

        // Sulla nuova data appare con i campi sovrascritti
        val compitiNuovaData = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-03").first()
        assertEquals(1, compitiNuovaData.size)
        assertEquals("Capitolo 3 con esercizi", compitiNuovaData[0].testo)
        assertEquals("2026-11-03", compitiNuovaData[0].dataConsegna)
        assertTrue(compitiNuovaData[0].modificato)
        assertEquals("2026-11-01", compitiNuovaData[0].dataConsegnaOriginale)

        // compitiIntervallo filtra sulla data risolta
        val compitiIntervallo = db.compitoDao().compitiIntervallo(ALUNNO_PREDEFINITO, "2026-11-01", "2026-11-04").first()
        assertEquals(1, compitiIntervallo.size)
        assertEquals("2026-11-03", compitiIntervallo[0].dataConsegna)
        assertEquals("Capitolo 3 con esercizi", compitiIntervallo[0].testo)
        assertTrue(compitiIntervallo[0].modificato)
    }

    @Test
    fun testMovingBackToOriginalDateClearsCompitoEdit() = runBlocking {
        val repository = RoomDiarioRepository(db)
        val compito = RigaCompito(
            chiave = "c_repo_1",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Italiano",
            testo = "Tema",
            docente = "Prof Neri"
        )
        db.compitoDao().upsertCompiti(listOf(compito))

        // Sposta data
        repository.spostaCompito("c_repo_1", "2026-11-05")
        var edit = db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_repo_1")
        assertNotNull(edit)
        assertEquals("2026-11-05", edit.dataConsegna)
        assertNull(edit.testo)

        // Riporta alla data originale -> compito_edit rimosso
        repository.spostaCompito("c_repo_1", "2026-11-01")
        edit = db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_repo_1")
        assertNull(edit)
    }

    @Test
    fun testRipristinaCompitoUndo() = runBlocking {
        val repository = RoomDiarioRepository(db)
        val compito = RigaCompito(
            chiave = "c_undo_1",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Arte",
            testo = "Disegno libero",
            docente = "Prof Blu"
        )
        db.compitoDao().upsertCompiti(listOf(compito))

        repository.spostaCompito("c_undo_1", "2026-11-08")
        val edit = db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_undo_1")
        assertNotNull(edit)
        assertEquals("2026-11-08", edit.dataConsegna)

        // UNDO tramite ripristinaCompito
        repository.ripristinaCompito("c_undo_1")
        assertNull(db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_undo_1"))

        val compitiOrig = repository.compitiPerData("2026-11-01").first()
        assertEquals(1, compitiOrig.size)
        assertEquals("Disegno libero", compitiOrig[0].testo)
        assertEquals("2026-11-01", compitiOrig[0].dataConsegna)
        assertFalse(compitiOrig[0].modificato)
    }

    @Test
    fun testEliminaEditOrfaniDuringApplicaSnapshot() = runBlocking {
        val repository = RoomDiarioRepository(db)
        val c1 = CompitoDiario(
            chiave = "c_snap_1",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Musica",
            testo = "Flauto",
            docente = "Prof Melodia"
        )
        val c2 = CompitoDiario(
            chiave = "c_snap_2",
            dataConsegna = "2026-11-02",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M2",
            materia = "Inglese",
            testo = "Unit 1",
            docente = "Prof Smith"
        )
        repository.applicaSnapshot(
            SnapshotSincronizzazione(
                compiti = listOf(c1, c2),
                materie = listOf(MateriaVista("M1", "Musica"), MateriaVista("M2", "Inglese")),
                scadenzeMancanti = emptySet()
            )
        )

        // Sposta entrambi
        repository.spostaCompito("c_snap_1", "2026-11-04")
        repository.spostaCompito("c_snap_2", "2026-11-05")
        assertNotNull(db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_snap_1"))
        assertNotNull(db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_snap_2"))

        // Nuovo snapshot in cui c2 è rimosso dal registro Argo
        repository.applicaSnapshot(
            SnapshotSincronizzazione(
                compiti = listOf(c1),
                materie = listOf(MateriaVista("M1", "Musica")),
                scadenzeMancanti = emptySet()
            )
        )

        // c_snap_1 ha ancora l'edit
        assertNotNull(db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_snap_1"))
        // c_snap_2 edit orfano è stato eliminato
        assertNull(db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, "c_snap_2"))
    }

    @Test
    fun testMigration2To3PreservesData() = runBlocking {
        db.close()
        val dbFile = context.getDatabasePath("myschooldiary.db")
        dbFile.delete()

        // Simula creazione DB schema v2 con dati preesistenti
        val driver = androidx.sqlite.driver.bundled.BundledSQLiteDriver()
        val conn = driver.open(dbFile.absolutePath)
        conn.execSQL("CREATE TABLE IF NOT EXISTS `compito` (`chiave` TEXT NOT NULL, `dataConsegna` TEXT NOT NULL, `dataAssegnazione` TEXT NOT NULL, `pkMateria` TEXT NOT NULL, `materia` TEXT NOT NULL, `testo` TEXT NOT NULL, `docente` TEXT NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE INDEX IF NOT EXISTS `index_compito_dataConsegna_materia_testo` ON `compito` (`dataConsegna`, `materia`, `testo`)")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `stato_fatto` (`chiave` TEXT NOT NULL, `fatto` INTEGER NOT NULL, `marcatoIl` INTEGER NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `profilo_materia` (`pkMateria` TEXT NOT NULL, `materia` TEXT NOT NULL, `icona` TEXT, `colore` INTEGER NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `pkMateria`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `alert` (`chiave` TEXT NOT NULL, `tipo` TEXT NOT NULL, `materia` TEXT NOT NULL, `docente` TEXT NOT NULL, `dataLezione` TEXT NOT NULL, `testo` TEXT NOT NULL, `sorteggiatoIl` INTEGER NOT NULL, `risoltoIl` INTEGER, `letto` INTEGER NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `sync_meta` (`alunnoId` TEXT NOT NULL, `ultimoTentativo` INTEGER, `ultimoSuccesso` INTEGER, `ultimoErrore` TEXT, `versioneClientArgo` TEXT NOT NULL, PRIMARY KEY(`alunnoId`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `orario` (`giorno` INTEGER NOT NULL, `slot` INTEGER NOT NULL, `materia` TEXT NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `giorno`, `slot`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        conn.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'a26771c57a30e041a70035dd40a242ef')")
        conn.execSQL("INSERT INTO `compito` VALUES ('c_v2', '2026-11-01', '2026-10-31', 'M1', 'Latino', 'Tradurre versione', 'Prof Cesare', '$ALUNNO_PREDEFINITO')")
        conn.execSQL("PRAGMA user_version = 2")
        conn.close()

        // Riapre con Room configurato con versione 3 e MIGRATION_2_3
        db = createAndroidDiarioDatabase(context)
        assertEquals(1, db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO))
        val compito = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-01").first()
        assertEquals(1, compito.size)
        assertEquals("c_v2", compito[0].chiave)
        assertEquals("Latino", compito[0].materia)
        assertFalse(compito[0].modificato)

        // Verifica che la tabella compito_edit sia stata creata dalla migrazione e accetti insert/query
        val edit = RigaCompitoEdit("c_v2", ALUNNO_PREDEFINITO, dataConsegna = "2026-11-02", testo = "Traduzione anticipata")
        db.compitoEditDao().upsertEdit(edit)
        val editedCompiti = db.compitoDao().compitiPerData(ALUNNO_PREDEFINITO, "2026-11-02").first()
        assertEquals(1, editedCompiti.size)
        assertEquals("Traduzione anticipata", editedCompiti[0].testo)
        assertTrue(editedCompiti[0].modificato)
        assertEquals("2026-11-01", editedCompiti[0].dataConsegnaOriginale)
    }

    @Test
    fun testMigration3To4PreservesDataAndSupportsCustomTasks() = runBlocking {
        db.close()
        val dbFile = context.getDatabasePath("myschooldiary.db")
        dbFile.delete()

        // Simula creazione DB schema v3 con dati preesistenti (senza colonna custom)
        val driver = androidx.sqlite.driver.bundled.BundledSQLiteDriver()
        val conn = driver.open(dbFile.absolutePath)
        conn.execSQL("CREATE TABLE IF NOT EXISTS `compito` (`chiave` TEXT NOT NULL, `dataConsegna` TEXT NOT NULL, `dataAssegnazione` TEXT NOT NULL, `pkMateria` TEXT NOT NULL, `materia` TEXT NOT NULL, `testo` TEXT NOT NULL, `docente` TEXT NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE INDEX IF NOT EXISTS `index_compito_dataConsegna_materia_testo` ON `compito` (`dataConsegna`, `materia`, `testo`)")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `stato_fatto` (`chiave` TEXT NOT NULL, `fatto` INTEGER NOT NULL, `marcatoIl` INTEGER NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `profilo_materia` (`pkMateria` TEXT NOT NULL, `materia` TEXT NOT NULL, `icona` TEXT, `colore` INTEGER NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `pkMateria`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `alert` (`chiave` TEXT NOT NULL, `tipo` TEXT NOT NULL, `materia` TEXT NOT NULL, `docente` TEXT NOT NULL, `dataLezione` TEXT NOT NULL, `testo` TEXT NOT NULL, `sorteggiatoIl` INTEGER NOT NULL, `risoltoIl` INTEGER, `letto` INTEGER NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `sync_meta` (`alunnoId` TEXT NOT NULL, `ultimoTentativo` INTEGER, `ultimoSuccesso` INTEGER, `ultimoErrore` TEXT, `versioneClientArgo` TEXT NOT NULL, PRIMARY KEY(`alunnoId`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `orario` (`giorno` INTEGER NOT NULL, `slot` INTEGER NOT NULL, `materia` TEXT NOT NULL, `alunnoId` TEXT NOT NULL, PRIMARY KEY(`alunnoId`, `giorno`, `slot`))")
        conn.execSQL("CREATE TABLE IF NOT EXISTS `compito_edit` (`chiave` TEXT NOT NULL, `alunnoId` TEXT NOT NULL, `dataConsegna` TEXT, `testo` TEXT, `modificatoIl` INTEGER NOT NULL, PRIMARY KEY(`alunnoId`, `chiave`))")
        conn.execSQL("CREATE INDEX IF NOT EXISTS `index_compito_edit_alunnoId_dataConsegna` ON `compito_edit` (`alunnoId`, `dataConsegna`)")
        conn.execSQL("INSERT INTO `compito` VALUES ('c_v3', '2026-11-01', '2026-10-31', 'M1', 'Latino', 'Tradurre versione', 'Prof Cesare', '$ALUNNO_PREDEFINITO')")
        conn.execSQL("PRAGMA user_version = 3")
        conn.close()

        // Riapre con Room v4 + MIGRATION_3_4
        db = createAndroidDiarioDatabase(context)
        val repository = RoomDiarioRepository(db)

        val compitiMigrati = repository.compitiPerData("2026-11-01").first()
        assertEquals(1, compitiMigrati.size)
        assertEquals("c_v3", compitiMigrati[0].chiave)
        assertFalse(compitiMigrati[0].custom)

        // Inserimento compito custom
        val customKey = repository.inserisciCompitoCustom("2026-11-01", "  Portare il compasso  ")
        assertTrue(customKey.isNotEmpty())
        val compitiConCustom = repository.compitiPerData("2026-11-01").first()
        assertEquals(2, compitiConCustom.size)
        val customCompito = compitiConCustom.first { it.chiave == customKey }
        assertTrue(customCompito.custom)
        assertEquals("COMPITO PERSONALE", customCompito.materia)
        assertEquals("Portare il compasso", customCompito.testo)
        assertEquals("", customCompito.docente)

        // applicaSnapshot con compiti Argo diversi NON elimina il compito custom
        val nuovoArgo = CompitoDiario(
            chiave = "c_argo_new",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M2",
            materia = "Fisica",
            testo = "Legge di Ohm",
            docente = "Prof Volta"
        )
        val esito = repository.applicaSnapshot(
            SnapshotSincronizzazione(
                compiti = listOf(nuovoArgo),
                materie = listOf(MateriaVista("M2", "Fisica")),
                scadenzeMancanti = emptySet()
            )
        )
        assertEquals(EsitoApplicazione.Applicato, esito)
        val dopoSync = repository.compitiPerData("2026-11-01").first()
        assertEquals(setOf("c_argo_new", customKey), dopoSync.map { it.chiave }.toSet())

        // Spostamento compito custom: aggiorna dataConsegna direttamente senza RigaCompitoEdit
        repository.spostaCompito(customKey, "2026-11-02")
        assertNull(db.compitoEditDao().trovaPerChiave(ALUNNO_PREDEFINITO, customKey))
        assertTrue(repository.compitiPerData("2026-11-01").first().none { it.chiave == customKey })
        val spostato = repository.compitiPerData("2026-11-02").first().single { it.chiave == customKey }
        assertFalse(spostato.modificato)
        assertNull(spostato.dataConsegnaOriginale)
        assertTrue(spostato.custom)

        // Segna fatto e poi elimina compito custom -> rimuove compito e stato_fatto
        repository.segnaFatto(customKey, true)
        assertEquals(true, db.statoFattoDao().statiFatto(ALUNNO_PREDEFINITO, setOf(customKey)).first()[customKey])
        repository.eliminaCompitoCustom(customKey)
        assertTrue(repository.compitiPerData("2026-11-02").first().isEmpty())
        assertTrue(db.statoFattoDao().tuttiStati(ALUNNO_PREDEFINITO).none { it.chiave == customKey })

        // Snapshot vuoto rifiutato solo se ci sono compiti sincronizzati; se ci sono solo custom viene applicato
        val customSoloKey = repository.inserisciCompitoCustom("2026-11-03", "Promemoria")
        repository.applicaSnapshot(
            SnapshotSincronizzazione(compiti = listOf(nuovoArgo), materie = emptyList(), scadenzeMancanti = emptySet())
        )
        assertEquals(
            EsitoApplicazione.Rifiutato,
            repository.applicaSnapshot(SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()))
        )
        assertTrue(repository.compitiPerData("2026-11-03").first().any { it.chiave == customSoloKey })
    }

    @Test
    fun testCompitiCustomDaoAndRepositoryBackupHelpers() = runBlocking {
        val repository = RoomDiarioRepository(db)

        // Compito sincronizzato (custom = false) non deve essere restituito da tuttiCompitiCustom
        db.compitoDao().upsertCompiti(
            listOf(
                RigaCompito(
                    chiave = "argo_1",
                    dataConsegna = "2026-11-01",
                    dataAssegnazione = "2026-10-31",
                    pkMateria = "M1",
                    materia = "Matematica",
                    testo = "Esercizi",
                    docente = "Prof Rossi",
                    alunnoId = ALUNNO_PREDEFINITO,
                    custom = false
                )
            )
        )
        val keyCustom = repository.inserisciCompitoCustom("2026-11-02", "Portare squadra")
        val listaCustom = repository.tuttiCompitiCustom()
        assertEquals(1, listaCustom.size)
        assertEquals(keyCustom, listaCustom[0].chiave)
        assertTrue(listaCustom[0].custom)

        // salvaCompitiCustom forza alunnoId attivo e custom = true
        val daImport = listOf(
            RigaCompito(
                chiave = "custom_import_1",
                dataConsegna = "2026-11-05",
                dataAssegnazione = "2026-11-04",
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = "Portare dizionario",
                docente = "",
                alunnoId = "ALTRO_ALUNNO",
                custom = false
            )
        )
        repository.salvaCompitiCustom(daImport)

        val tuttiDopoImport = repository.tuttiCompitiCustom()
        assertEquals(2, tuttiDopoImport.size)
        val importato = tuttiDopoImport.first { it.chiave == "custom_import_1" }
        assertEquals(ALUNNO_PREDEFINITO, importato.alunnoId)
        assertTrue(importato.custom)
        assertEquals("Portare dizionario", importato.testo)

        // Verifica anche che salvaCompitiCustom(emptyList()) non alteri il DB
        repository.salvaCompitiCustom(emptyList())
        assertEquals(2, repository.tuttiCompitiCustom().size)
    }
}
