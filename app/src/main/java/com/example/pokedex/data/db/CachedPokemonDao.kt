package com.example.pokedex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedPokemonDao {

    @Query("SELECT * FROM cached_pokemon ORDER BY pokemonId ASC")
    fun observeAllCached(): Flow<List<CachedPokemonEntity>>

    @Query("SELECT * FROM cached_pokemon ORDER BY pokemonId ASC")
    suspend fun getAllCached(): List<CachedPokemonEntity>

    @Query("SELECT cachedAt FROM cached_pokemon ORDER BY cachedAt DESC LIMIT 1")
    suspend fun getListCacheTimestamp(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<CachedPokemonEntity>)

    @Query("DELETE FROM cached_pokemon")
    suspend fun clearList()

    @Query("SELECT * FROM cached_pokemon_detail WHERE pokemonId = :id")
    suspend fun getDetail(id: Int): CachedPokemonDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetail(detail: CachedPokemonDetailEntity)

    @Query("DELETE FROM cached_pokemon_detail WHERE pokemonId = :id")
    suspend fun deleteDetail(id: Int)
}