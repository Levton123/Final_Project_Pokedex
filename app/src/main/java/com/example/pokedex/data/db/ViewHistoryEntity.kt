package com.example.pokedex.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "view_history")
data class ViewHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pokemonId: Int,
    val pokemonName: String,
    val profileId: Long = 0L,
    val viewedAt: Long = System.currentTimeMillis()
)