package com.example.pokedex

import app.cash.turbine.test
import com.example.pokedex.data.db.FavouriteDao
import com.example.pokedex.data.db.FavouriteEntity
import com.example.pokedex.data.preferences.AppPreferences
import com.example.pokedex.data.repository.FavouriteRepository
import com.example.pokedex.data.repository.FavouriteRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FavouriteRepositoryUnitTest {

    private lateinit var dao: FavouriteDao
    private lateinit var preferences: AppPreferences
    private lateinit var repository: FavouriteRepository

    private val profileId = 1L

    @Before
    fun setup() {
        dao = mockk(relaxed = true)
        preferences = mockk()
        every { preferences.activeProfileId } returns flowOf(profileId)
        coEvery { preferences.activeProfileId } returns flowOf(profileId)

        repository = FavouriteRepositoryImpl(dao, preferences)
    }

    @Test
    fun `favouriteIds emits list from dao for active profile`() = runTest {
        every { dao.getFavouriteIds(profileId) } returns flowOf(listOf(1, 2, 3))
        val repo = FavouriteRepositoryImpl(dao, preferences)

        repo.favouriteIds.test {
            assertEquals(listOf(1, 2, 3), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `favourites emits entity list from dao for active profile`() = runTest {
        val entities = listOf(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = profileId))
        every { dao.getFavourites(profileId) } returns flowOf(entities)
        val repo = FavouriteRepositoryImpl(dao, preferences)

        repo.favourites.test {
            assertEquals(entities, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addFavourite inserts entity with correct pokemonId, name and profileId`() = runTest {
        repository.addFavourite(42, "mewtwo")

        coVerify {
            dao.insert(match {
                it.pokemonId == 42 && it.pokemonName == "mewtwo" && it.profileId == profileId
            })
        }
    }

    @Test
    fun `removeFavourite calls dao delete with correct pokemonId and profileId`() = runTest {
        repository.removeFavourite(7)

        coVerify { dao.delete(7, profileId) }
    }

    @Test
    fun `isFavourite returns true when pokemonId is in active profile favourites`() = runTest {
        coEvery { dao.getFavouriteIds(profileId) } returns flowOf(listOf(1, 2, 3))

        assertTrue(repository.isFavourite(1))
    }

    @Test
    fun `isFavourite returns false when pokemonId is not in active profile favourites`() = runTest {
        coEvery { dao.getFavouriteIds(profileId) } returns flowOf(emptyList())

        assertFalse(repository.isFavourite(99))
    }
}