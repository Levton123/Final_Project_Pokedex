package com.example.pokedex

import com.example.pokedex.data.db.UserProfileEntity
import com.example.pokedex.data.repository.UserProfileRepository
import com.example.pokedex.ui.viewmodel.ProfileViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: UserProfileRepository
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        every { repository.allProfiles } returns flowOf(emptyList())
        every { repository.activeProfileId } returns flowOf(null)
        viewModel = ProfileViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `createProfile delegates to repository`() = runTest {
        viewModel.createProfile("Brock", "🔥")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.createProfile("Brock", "🔥") }
    }

    @Test
    fun `createProfile with blank name does nothing`() = runTest {
        viewModel.createProfile("   ", "🎮")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { repository.createProfile(any(), any()) }
    }

    @Test
    fun `selectProfile delegates to repository`() = runTest {
        viewModel.selectProfile(7L)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.selectProfile(7L) }
    }

    @Test
    fun `deleteProfile delegates to repository`() = runTest {
        val profile = UserProfileEntity(id = 3L, name = "Gary", avatarEmoji = "🏆")
        viewModel.deleteProfile(profile)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.deleteProfile(profile) }
    }

    @Test
    fun `uiState initial profiles are empty`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(emptyList<UserProfileEntity>(), viewModel.uiState.value.profiles)
    }

    @Test
    fun `uiState reflects profiles from repository`() = runTest {
        val profiles = listOf(
            UserProfileEntity(id = 1L, name = "Ash", avatarEmoji = "🎮"),
            UserProfileEntity(id = 2L, name = "Misty", avatarEmoji = "💧")
        )
        every { repository.allProfiles } returns flowOf(profiles)
        every { repository.activeProfileId } returns flowOf(1L)

        val vm = ProfileViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, vm.uiState.value.profiles.size)
        assertEquals(1L, vm.uiState.value.activeProfileId)
        assertEquals("Ash", vm.uiState.value.activeProfile?.name)
    }
}