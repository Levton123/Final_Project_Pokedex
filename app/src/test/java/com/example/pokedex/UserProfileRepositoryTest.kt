package com.example.pokedex

import com.example.pokedex.data.db.FavouriteDao
import com.example.pokedex.data.db.NoteDao
import com.example.pokedex.data.db.UserProfileDao
import com.example.pokedex.data.db.UserProfileEntity
import com.example.pokedex.data.db.ViewHistoryDao
import com.example.pokedex.data.preferences.AppPreferences
import com.example.pokedex.data.repository.UserProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class UserProfileRepositoryTest {

    private lateinit var userProfileDao: UserProfileDao
    private lateinit var preferences: AppPreferences
    private lateinit var favouriteDao: FavouriteDao
    private lateinit var viewHistoryDao: ViewHistoryDao
    private lateinit var noteDao: NoteDao
    private lateinit var repository: UserProfileRepository

    private val activeProfileId = 1L

    @Before
    fun setup() {
        userProfileDao = mockk(relaxed = true)
        preferences = mockk(relaxed = true)
        favouriteDao = mockk(relaxed = true)
        viewHistoryDao = mockk(relaxed = true)
        noteDao = mockk(relaxed = true)

        every { preferences.activeProfileId } returns flowOf(activeProfileId)
        every { userProfileDao.getAllProfiles() } returns flowOf(emptyList())

        repository = UserProfileRepository(
            userProfileDao, preferences, favouriteDao, viewHistoryDao, noteDao
        )
    }

    @Test
    fun `createProfile inserts profile and returns id`() = runTest {
        coEvery { userProfileDao.insert(any()) } returns 42L
        coEvery { userProfileDao.count() } returns 1

        val id = repository.createProfile("Ash", "🎮")

        assertEquals(42L, id)
        coVerify { userProfileDao.insert(match { it.name == "Ash" && it.avatarEmoji == "🎮" }) }
    }

    @Test
    fun `createProfile sets profile as active after creation`() = runTest {
        coEvery { userProfileDao.insert(any()) } returns 1L
        coEvery { userProfileDao.count() } returns 1

        repository.createProfile("Misty", "💧")

        coVerify { preferences.setActiveProfileId(1L) }
    }

    @Test
    fun `createProfile migrates orphan data when it is the first profile`() = runTest {
        coEvery { userProfileDao.insert(any()) } returns 5L
        coEvery { userProfileDao.count() } returns 0

        repository.createProfile("Brock", "🔥")

        coVerify { favouriteDao.migrateProfileId(0L, 5L) }
        coVerify { viewHistoryDao.migrateProfileId(0L, 5L) }
        coVerify { noteDao.migrateProfileId(0L, 5L) }
    }

    @Test
    fun `selectProfile saves profileId to preferences`() = runTest {
        repository.selectProfile(99L)

        coVerify { preferences.setActiveProfileId(99L) }
    }

    @Test
    fun `clearUserData clears favourites, history and notes for active profile`() = runTest {
        repository.clearUserData()

        coVerify { favouriteDao.clearAllForProfile(activeProfileId) }
        coVerify { viewHistoryDao.clearAllForProfile(activeProfileId) }
        coVerify { noteDao.clearAllForProfile(activeProfileId) }
    }

    @Test
    fun `deleteProfile calls dao delete`() = runTest {
        val profile = UserProfileEntity(id = 5L, name = "Gary", avatarEmoji = "🏆")

        repository.deleteProfile(profile)

        coVerify { userProfileDao.delete(profile) }
    }

    @Test
    fun `deleteProfile switches active profile when deleting the active one`() = runTest {
        val activeProfile = UserProfileEntity(id = activeProfileId, name = "Ash", avatarEmoji = "🎮")
        val otherProfile = UserProfileEntity(id = 2L, name = "Misty", avatarEmoji = "💧")
        every { userProfileDao.getAllProfiles() } returns flowOf(listOf(activeProfile, otherProfile))

        val repo = UserProfileRepository(userProfileDao, preferences, favouriteDao, viewHistoryDao, noteDao)

        repo.deleteProfile(activeProfile)

        coVerify { preferences.setActiveProfileId(any()) }
    }
}