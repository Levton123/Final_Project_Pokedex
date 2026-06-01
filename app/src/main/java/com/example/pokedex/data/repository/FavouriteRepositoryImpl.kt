package com.example.pokedex.data.repository

import com.example.pokedex.data.db.FavouriteDao
import com.example.pokedex.data.db.FavouriteEntity
import com.example.pokedex.data.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavouriteRepositoryImpl @Inject constructor(
    private val dao: FavouriteDao,
    private val preferences: AppPreferences
) : FavouriteRepository {

    private suspend fun currentProfileId(): Long =
        preferences.activeProfileId.first() ?: 0L

    override val favouriteIds: Flow<List<Int>> =
        preferences.activeProfileId.flatMapLatest { profileId ->
            dao.getFavouriteIds(profileId ?: 0L)
        }

    override val favourites: Flow<List<FavouriteEntity>> =
        preferences.activeProfileId.flatMapLatest { profileId ->
            dao.getFavourites(profileId ?: 0L)
        }

    override suspend fun addFavourite(pokemonId: Int, pokemonName: String) {
        dao.insert(
            FavouriteEntity(
                pokemonId = pokemonId,
                pokemonName = pokemonName,
                profileId = currentProfileId()
            )
        )
    }

    override suspend fun removeFavourite(pokemonId: Int) {
        dao.delete(pokemonId, currentProfileId())
    }

    override suspend fun isFavourite(pokemonId: Int): Boolean {
        return dao.getFavouriteIds(currentProfileId()).first().contains(pokemonId)
    }
}