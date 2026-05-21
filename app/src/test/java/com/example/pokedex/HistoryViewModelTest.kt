package com.example.pokedex

import app.cash.turbine.test
import com.example.pokedex.data.db.ViewHistoryDao
import com.example.pokedex.data.db.ViewHistoryEntity
import com.example.pokedex.data.preferences.AppPreferences
import com.example.pokedex.ui.viewmodel.HistoryViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewHistoryDao: ViewHistoryDao
    private lateinit var preferences: AppPreferences

    private val profileId = 1L

    @Before
    fun setup() {
        viewHistoryDao = mockk(relaxed = true)
        preferences = mockk()
    }

    @Test
    fun `history emits entries from dao for active profile`() = runTest {
        val entries = listOf(
            ViewHistoryEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = profileId, viewedAt = 1000L),
            ViewHistoryEntity(pokemonId = 4, pokemonName = "charmander", profileId = profileId, viewedAt = 2000L)
        )
        every { preferences.activeProfileId } returns flowOf(profileId)
        every { viewHistoryDao.getHistory(profileId) } returns flowOf(entries)

        val vm = HistoryViewModel(viewHistoryDao, preferences)

        vm.history.test {
            val initial = awaitItem()
            if (initial.isEmpty()) {
                advanceUntilIdle()
                val actual = awaitItem()
                assertEquals(2, actual.size)
            } else {
                assertEquals(2, initial.size)
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `history emits empty list when no entries exist`() = runTest {
        every { preferences.activeProfileId } returns flowOf(profileId)
        every { viewHistoryDao.getHistory(profileId) } returns flowOf(emptyList())

        val vm = HistoryViewModel(viewHistoryDao, preferences)

        advanceUntilIdle()
        assertEquals(0, vm.history.value.size)
    }

    @Test
    fun `clearHistory calls dao clearAllForProfile with active profileId`() = runTest {
        every { preferences.activeProfileId } returns flowOf(profileId)
        every { viewHistoryDao.getHistory(profileId) } returns flowOf(emptyList())

        val vm = HistoryViewModel(viewHistoryDao, preferences)

        vm.clearHistory()
        advanceUntilIdle()

        coVerify { viewHistoryDao.clearAllForProfile(profileId) }
    }

    @Test
    fun `history reflects profile switch reactively`() = runTest {
        val profileIdFlow = MutableStateFlow<Long?>(1L)

        val profile1Entries = listOf(
            ViewHistoryEntity(pokemonId = 1, pokemonName = "bulbasaur", profileId = 1L, viewedAt = 1000L)
        )
        val profile2Entries = listOf(
            ViewHistoryEntity(pokemonId = 4, pokemonName = "charmander", profileId = 2L, viewedAt = 2000L)
        )

        every { preferences.activeProfileId } returns profileIdFlow
        every { viewHistoryDao.getHistory(1L) } returns flowOf(profile1Entries)
        every { viewHistoryDao.getHistory(2L) } returns flowOf(profile2Entries)

        val vm = HistoryViewModel(viewHistoryDao, preferences)

        advanceUntilIdle()
        assertTrue(
            "First profile should have bulbasaur",
            vm.history.value.any { it.pokemonName == "bulbasaur" }
        )

        profileIdFlow.value = 2L
        advanceUntilIdle()
        assertTrue(
            "Second profile should have charmander",
            vm.history.value.any { it.pokemonName == "charmander" }
        )
    }
}