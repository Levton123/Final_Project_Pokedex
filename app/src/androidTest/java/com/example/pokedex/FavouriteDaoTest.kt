package com.example.pokedex

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.example.pokedex.data.db.FavouriteDao
import com.example.pokedex.data.db.FavouriteEntity
import com.example.pokedex.data.db.PokedexDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FavouriteDaoTest {

    private lateinit var db: PokedexDatabase
    private lateinit var dao: FavouriteDao

    private val profileId = 1L

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PokedexDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.favouriteDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insert_thenGetFavouriteIds_returnsCorrectId() = runTest {
        dao.insert(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = profileId))

        dao.getFavouriteIds(profileId).test {
            assertTrue(awaitItem().contains(1))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun delete_thenGetFavouriteIds_doesNotContainDeletedId() = runTest {
        dao.insert(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = profileId))
        dao.insert(FavouriteEntity(pokemonId = 2, pokemonName = "ivysaur", profileId = profileId))

        dao.delete(1, profileId)

        dao.getFavouriteIds(profileId).test {
            val ids = awaitItem()
            assertFalse(ids.contains(1))
            assertTrue(ids.contains(2))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getFavouriteIds_isIsolatedByProfile() = runTest {
        dao.insert(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = 1L))
        dao.insert(FavouriteEntity(pokemonId = 2, pokemonName = "ivysaur", profileId = 2L))

        dao.getFavouriteIds(1L).test {
            val ids = awaitItem()
            assertTrue(ids.contains(1))
            assertFalse(ids.contains(2))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun clearAllForProfile_removesOnlyThatProfilesFavourites() = runTest {
        dao.insert(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = 1L))
        dao.insert(FavouriteEntity(pokemonId = 2, pokemonName = "ivysaur", profileId = 2L))

        dao.clearAllForProfile(1L)

        dao.getFavouriteIds(1L).test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
        dao.getFavouriteIds(2L).test {
            assertTrue(awaitItem().contains(2))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getFavouriteIds_emitsNewListAfterInsert() = runTest {
        dao.getFavouriteIds(profileId).test {
            assertTrue(awaitItem().isEmpty())

            dao.insert(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = profileId))
            assertTrue(awaitItem().contains(1))

            dao.insert(FavouriteEntity(pokemonId = 2, pokemonName = "ivysaur", profileId = profileId))
            assertEquals(2, awaitItem().size)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getFavourites_returnsFullEntityWithName() = runTest {
        dao.insert(FavouriteEntity(pokemonId = 25, pokemonName = "pikachu", profileId = profileId))

        dao.getFavourites(profileId).test {
            val item = awaitItem().first()
            assertEquals(25, item.pokemonId)
            assertEquals("pikachu", item.pokemonName)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun migrateProfileId_movesEntitiesToNewProfile() = runTest {
        dao.insert(FavouriteEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = 0L))
        dao.insert(FavouriteEntity(pokemonId = 4, pokemonName = "charmander", profileId = 0L))

        dao.migrateProfileId(oldProfileId = 0L, newProfileId = 1L)

        dao.getFavouriteIds(1L).test {
            val ids = awaitItem()
            assertTrue(ids.contains(1))
            assertTrue(ids.contains(4))
            cancelAndIgnoreRemainingEvents()
        }
        dao.getFavouriteIds(0L).test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}