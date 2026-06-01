package com.example.pokedex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes WHERE pokemonId = :pokemonId AND profileId = :profileId ORDER BY updatedAt DESC")
    fun getNotesForPokemon(pokemonId: Int, profileId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun getAllNotes(profileId: Long): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteById(noteId: Long)

    @Query("UPDATE notes SET profileId = :newProfileId WHERE profileId = :oldProfileId")
    suspend fun migrateProfileId(oldProfileId: Long, newProfileId: Long)

    @Query("DELETE FROM notes WHERE profileId = :profileId")
    suspend fun clearAllForProfile(profileId: Long)

    @Query("DELETE FROM notes")
    suspend fun clearAllNotes()
}