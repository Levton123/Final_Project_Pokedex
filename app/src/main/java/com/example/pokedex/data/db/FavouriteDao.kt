package com.example.pokedex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouriteDao {

    @Query("SELECT * FROM favourites WHERE profileId = :profileId ORDER BY addedAt DESC")
    fun getFavourites(profileId: Long): Flow<List<FavouriteEntity>>

    @Query("SELECT pokemonId FROM favourites WHERE profileId = :profileId")
    fun getFavouriteIds(profileId: Long): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favourite: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE pokemonId = :pokemonId AND profileId = :profileId")
    suspend fun delete(pokemonId: Int, profileId: Long)

    @Query("UPDATE favourites SET profileId = :newProfileId WHERE profileId = :oldProfileId")
    suspend fun migrateProfileId(oldProfileId: Long, newProfileId: Long)

    @Query("DELETE FROM favourites WHERE profileId = :profileId")
    suspend fun clearAllForProfile(profileId: Long)

    @Query("DELETE FROM favourites")
    suspend fun clearAll()
}