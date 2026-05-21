package com.example.pokedex.data.repository

import com.example.pokedex.data.db.FavouriteEntity
import kotlinx.coroutines.flow.Flow

interface FavouriteRepository {
    val favouriteIds: Flow<List<Int>>
    val favourites: Flow<List<FavouriteEntity>>
    suspend fun addFavourite(pokemonId: Int, pokemonName: String)
    suspend fun removeFavourite(pokemonId: Int)
    suspend fun isFavourite(pokemonId: Int): Boolean
}