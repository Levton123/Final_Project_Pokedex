package com.example.pokedex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.data.db.ViewHistoryDao
import com.example.pokedex.data.db.ViewHistoryEntity
import com.example.pokedex.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val viewHistoryDao: ViewHistoryDao,
    private val preferences: AppPreferences
) : ViewModel() {

    val history: StateFlow<List<ViewHistoryEntity>> =
        preferences.activeProfileId.flatMapLatest { profileId ->
            viewHistoryDao.getHistory(profileId ?: 0L)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun clearHistory() {
        viewModelScope.launch {
            val profileId = preferences.activeProfileId.first() ?: 0L
            viewHistoryDao.clearAllForProfile(profileId)
        }
    }
}