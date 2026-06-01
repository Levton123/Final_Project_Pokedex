package com.example.pokedex

import com.example.pokedex.data.db.FavouriteEntity
import com.example.pokedex.data.repository.FavouriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeFavouriteRepository : FavouriteRepository {

    private val _favourites = MutableStateFlow<List<FavouriteEntity>>(emptyList())

    override val favouriteIds: Flow<List<Int>> = _favourites.map { list -> list.map { it.pokemonId } }
    override val favourites: Flow<List<FavouriteEntity>> = _favourites

    val addedFavourites = mutableListOf<Pair<Int, String>>()
    val removedFavourites = mutableListOf<Int>()

    override suspend fun addFavourite(pokemonId: Int, pokemonName: String) {
        addedFavourites.add(pokemonId to pokemonName)
        if (_favourites.value.none { it.pokemonId == pokemonId }) {
            _favourites.value = _favourites.value + FavouriteEntity(
                pokemonId = pokemonId,
                pokemonName = pokemonName,
                profileId = 0L
            )
        }
    }

    override suspend fun removeFavourite(pokemonId: Int) {
        removedFavourites.add(pokemonId)
        _favourites.value = _favourites.value.filter { it.pokemonId != pokemonId }
    }

    override suspend fun isFavourite(pokemonId: Int): Boolean =
        _favourites.value.any { it.pokemonId == pokemonId }

    fun setFavourites(ids: List<Int>) {
        _favourites.value = ids.map { FavouriteEntity(pokemonId = it, pokemonName = "pokemon_$it", profileId = 0L) }
    }
}