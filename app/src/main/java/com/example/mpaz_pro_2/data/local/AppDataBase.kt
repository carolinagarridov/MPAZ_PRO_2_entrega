package com.example.mpaz_pro_2.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base local SQLite (Room): SOLO sesión de usuario y datos livianos del dispositivo.
 * Usuarios, objetivos, preguntas, intentos e informes viven en MySQL y se consumen vía API Gateway.
 */
@Database(
    entities = [SessionEntity::class, LocalProfileEntity::class],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun localProfileDao(): LocalProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val app = context.applicationContext
                // Elimina la BD antigua (guardaba contraseñas y datos que ahora viven en el servidor).
                app.deleteDatabase("mpaz_database_v8")
                val instance = Room.databaseBuilder(app, AppDatabase::class.java, "mpaz_local_v9")
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}