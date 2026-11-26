package it.sparetimedevlabs.myschooldiary.data

import androidx.room.Room
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun createIosDiarioDatabase(): DiarioDatabase {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    val dbFilePath = requireNotNull(documentDirectory?.path) + "/myschooldiary.db"
    return getRoomDatabase(
        Room.databaseBuilder<DiarioDatabase>(
            name = dbFilePath,
            factory = { DiarioDatabaseConstructor.initialize() }
        )
    )
}
