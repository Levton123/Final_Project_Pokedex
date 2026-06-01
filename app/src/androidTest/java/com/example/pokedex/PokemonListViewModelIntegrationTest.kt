package com.example.pokedex

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokedex.data.db.PokedexDatabase
import com.example.pokedex.data.preferences.AppPreferences
import com.example.pokedex.data.preferences.SortOrder
import com.example.pokedex.data.repository.FavouriteRepository
import com.example.pokedex.data.repository.FavouriteRepositoryImpl
import com.example.pokedex.ui.PokemonListEvent
import com.example.pokedex.ui.PokemonListUiState
import com.example.pokedex.ui.PokemonListViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class PokemonListViewModelIntegrationTest {

    private lateinit var db: PokedexDatabase
    private lateinit var favouriteRepository: FavouriteRepository
    private lateinit var fakePokemonRepo: FakePokemonRepository
    private lateinit var appPreferences: AppPreferences
    private val profileIdFlow = MutableStateFlow<Long?>(1L)
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PokedexDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        appPreferences = mockk {
            every { sortOrder } returns MutableStateFlow(SortOrder.BY_ID)
            every { activeProfileId } returns profileIdFlow
        }

        favouriteRepository = FavouriteRepositoryImpl(db.favouriteDao(), appPreferences)
        fakePokemonRepo = FakePokemonRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        if (db.isOpen) db.close()
    }

    private fun createVm() = PokemonListViewModel(
        pokemonRepository = fakePokemonRepo,
        favouriteRepository = favouriteRepository,
        appPreferences = appPreferences,
        cachedPokemonDao = db.cachedPokemonDao(),
        json = Json { ignoreUnknownKeys = true },
        dispatcher = testDispatcher
    )

    private fun isFavouriteInDb(pokemonId: Int): Boolean = runBlocking(Dispatchers.IO) {
        db.favouriteDao().getFavouriteIds(1L).first().contains(pokemonId)
    }

    @Test
    fun addFavourite_persists_inRoom() = runTest(testDispatcher) {
        val vm = createVm()
        advanceUntilIdle()

        vm.onEvent(PokemonListEvent.AddFavourite(1, "bulbasaur"))
        advanceUntilIdle()

        assertTrue("Pokemon 1 should be in favourites", isFavouriteInDb(1))
    }

    @Test
    fun removeFavourite_removesFromRoom() = runTest(testDispatcher) {
        val vm = createVm()
        advanceUntilIdle()

        vm.onEvent(PokemonListEvent.AddFavourite(1, "bulbasaur"))
        advanceUntilIdle()
        assertTrue("Should contain 1 after add", isFavouriteInDb(1))

        vm.onEvent(PokemonListEvent.RemoveFavourite(1))
        advanceUntilIdle()

        assertFalse("Should not contain 1 after remove", isFavouriteInDb(1))
    }

    @Test
    fun errorState_thenRetry_transitionsToSuccess() = runTest(testDispatcher) {
        fakePokemonRepo.pokemonListResult = Result.failure(Exception("Timeout"))
        val vm = createVm()
        advanceUntilIdle()

        assertTrue(
            "Should be Error after failed load",
            vm.uiState.value is PokemonListUiState.Error
        )

        fakePokemonRepo.pokemonListResult = Result.success(FakePokemonRepository.defaultPokemonList())
        vm.onEvent(PokemonListEvent.Retry)
        advanceUntilIdle()

        assertTrue(
            "Should be Success after retry",
            vm.uiState.value is PokemonListUiState.Success
        )
    }
}