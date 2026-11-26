package it.sparetimedevlabs.myschooldiary.data

import android.content.Context
import androidx.room.Room

fun createAndroidDiarioDatabase(context: Context): DiarioDatabase {
    return getRoomDatabase(
        Room.databaseBuilder<DiarioDatabase>(
            context = context.applicationContext,
            name = "myschooldiary.db"
        )
    )
}
