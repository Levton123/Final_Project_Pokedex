package com.example.pokedex.data.repository

import com.example.pokedex.data.db.FavouriteDao
import com.example.pokedex.data.db.NoteDao
import com.example.pokedex.data.db.UserProfileDao
import com.example.pokedex.data.db.UserProfileEntity
import com.example.pokedex.data.db.ViewHistoryDao
import com.example.pokedex.data.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserProfileRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
    private val preferences: AppPreferences,
    private val favouriteDao: FavouriteDao,
    private val viewHistoryDao: ViewHistoryDao,
    private val noteDao: NoteDao
) {
    val allProfiles: Flow<List<UserProfileEntity>> = userProfileDao.getAllProfiles()
    val activeProfileId: Flow<Long?> = preferences.activeProfileId

    suspend fun createProfile(name: String, emoji: String): Long {
        val isFirst = userProfileDao.count() == 0
        val id = userProfileDao.insert(UserProfileEntity(name = name, avatarEmoji = emoji))
        if (isFirst) {
            favouriteDao.migrateProfileId(0L, id)
            viewHistoryDao.migrateProfileId(0L, id)
            noteDao.migrateProfileId(0L, id)
        }
        preferences.setActiveProfileId(id)
        return id
    }

    suspend fun selectProfile(profileId: Long) {
        preferences.setActiveProfileId(profileId)
    }

    suspend fun deleteProfile(profile: UserProfileEntity) {
        favouriteDao.clearAllForProfile(profile.id)
        viewHistoryDao.clearAllForProfile(profile.id)
        noteDao.clearAllForProfile(profile.id)
        userProfileDao.delete(profile)
        val currentActiveId = preferences.activeProfileId.first()
        if (currentActiveId == profile.id) {
            val remaining = userProfileDao.getAllProfiles().first().filter { it.id != profile.id }
            preferences.setActiveProfileId(remaining.firstOrNull()?.id)
        }
    }

    suspend fun getProfileById(id: Long): UserProfileEntity? =
        userProfileDao.getProfileById(id)

    suspend fun clearUserData() {
        val profileId = preferences.activeProfileId.first() ?: 0L
        favouriteDao.clearAllForProfile(profileId)
        viewHistoryDao.clearAllForProfile(profileId)
        noteDao.clearAllForProfile(profileId)
    }
}