package com.example.pokedex.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pokemonId: Int,
    val pokemonName: String,
    val text: String,
    val profileId: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)