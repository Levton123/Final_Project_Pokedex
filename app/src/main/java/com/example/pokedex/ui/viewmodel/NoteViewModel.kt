package com.example.pokedex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.data.db.NoteDao
import com.example.pokedex.data.db.NoteEntity
import com.example.pokedex.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NoteViewModel @Inject constructor(
    private val noteDao: NoteDao,
    private val preferences: AppPreferences
) : ViewModel() {

    private suspend fun currentProfileId(): Long =
        preferences.activeProfileId.first() ?: 0L

    fun getAllNotes(): Flow<List<NoteEntity>> =
        preferences.activeProfileId.flatMapLatest { profileId ->
            noteDao.getAllNotes(profileId ?: 0L)
        }

    fun getNotesForPokemon(pokemonId: Int): Flow<List<NoteEntity>> =
        preferences.activeProfileId.flatMapLatest { profileId ->
            noteDao.getNotesForPokemon(pokemonId, profileId ?: 0L)
        }

    fun addNote(pokemonId: Int, pokemonName: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            noteDao.insert(
                NoteEntity(
                    pokemonId = pokemonId,
                    pokemonName = pokemonName,
                    text = text.trim(),
                    profileId = currentProfileId()
                )
            )
        }
    }

    fun updateNote(note: NoteEntity, newText: String) {
        if (newText.isBlank()) return
        viewModelScope.launch {
            noteDao.update(note.copy(text = newText.trim(), updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            noteDao.deleteById(noteId)
        }
    }
}