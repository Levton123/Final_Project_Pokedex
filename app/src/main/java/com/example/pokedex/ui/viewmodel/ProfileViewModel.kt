package com.example.pokedex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.data.db.UserProfileEntity
import com.example.pokedex.data.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val profiles: List<UserProfileEntity> = emptyList(),
    val activeProfileId: Long? = null
) {
    val activeProfile: UserProfileEntity?
        get() = profiles.firstOrNull { it.id == activeProfileId }
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: UserProfileRepository
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.allProfiles,
        repository.activeProfileId
    ) { profiles, activeId ->
        ProfileUiState(profiles = profiles, activeProfileId = activeId)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState())

    fun createProfile(name: String, emoji: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createProfile(name.trim(), emoji)
        }
    }

    fun selectProfile(profileId: Long) {
        viewModelScope.launch {
            repository.selectProfile(profileId)
        }
    }

    fun deleteProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
        }
    }
}