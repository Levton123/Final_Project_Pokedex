package com.example.pokedex.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_pokemon")
data class CachedPokemonEntity(
    @PrimaryKey
    val pokemonId: Int,
    val name: String,
    val url: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_pokemon_detail")
data class CachedPokemonDetailEntity(
    @PrimaryKey
    val pokemonId: Int,
    val name: String,
    val height: Int,
    val weight: Int,
    val frontDefaultSprite: String?,
    val frontShinySprite: String?,
    val officialArtworkSprite: String?,
    val typesJson: String,
    val abilitiesJson: String,
    val statsJson: String,
    val cachedAt: Long = System.currentTimeMillis()
)