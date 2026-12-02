package com.example.mpaz_pro_2.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Única fila (id = 1): la sesión del usuario que inició sesión en ESTE dispositivo. */
@Entity(tableName = "session")
data class SessionEntity(
    @PrimaryKey val id: Int = 1,
    val token: String,
    val username: String,
    val name: String,
    val role: String,
    val expiresAtMillis: Long
)

/** Dato liviano del dispositivo: la foto de perfil es una URI local, por eso no viaja al servidor. */
@Entity(tableName = "local_profile")
data class LocalProfileEntity(
    @PrimaryKey val username: String,
    val imageUri: String
)

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(session: SessionEntity)

    @Query("SELECT * FROM session WHERE id = 1 LIMIT 1")
    suspend fun get(): SessionEntity?

    @Query("SELECT * FROM session WHERE id = 1 LIMIT 1")
    fun observe(): Flow<SessionEntity?>

    @Query("DELETE FROM session")
    suspend fun clear()
}

@Dao
interface LocalProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: LocalProfileEntity)

    @Query("SELECT * FROM local_profile WHERE username = :username LIMIT 1")
    suspend fun get(username: String): LocalProfileEntity?

    @Query("SELECT * FROM local_profile")
    fun observeAll(): Flow<List<LocalProfileEntity>>
}