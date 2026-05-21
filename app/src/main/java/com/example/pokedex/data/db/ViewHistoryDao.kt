package com.example.pokedex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ViewHistoryDao {

    @Query("SELECT * FROM view_history WHERE profileId = :profileId ORDER BY viewedAt DESC LIMIT 50")
    fun getHistory(profileId: Long): Flow<List<ViewHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: ViewHistoryEntity)

    @Query("UPDATE view_history SET viewedAt = :viewedAt WHERE pokemonId = :pokemonId AND profileId = :profileId")
    suspend fun updateTimestamp(pokemonId: Int, profileId: Long, viewedAt: Long)

    @Query("SELECT COUNT(*) FROM view_history WHERE pokemonId = :pokemonId AND profileId = :profileId")
    suspend fun exists(pokemonId: Int, profileId: Long): Int

    suspend fun upsert(entry: ViewHistoryEntity) {
        if (exists(entry.pokemonId, entry.profileId) > 0) {
            updateTimestamp(entry.pokemonId, entry.profileId, entry.viewedAt)
        } else {
            insert(entry)
        }
    }

    @Query("UPDATE view_history SET profileId = :newProfileId WHERE profileId = :oldProfileId")
    suspend fun migrateProfileId(oldProfileId: Long, newProfileId: Long)

    @Query("DELETE FROM view_history WHERE profileId = :profileId")
    suspend fun clearAllForProfile(profileId: Long)

    @Query("DELETE FROM view_history")
    suspend fun clearAll()
}