package com.example.pokedex.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favourites",
    indices = [Index(value = ["profileId", "pokemonId"], unique = true)]
)
data class FavouriteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pokemonId: Int,
    val pokemonName: String,
    val profileId: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)