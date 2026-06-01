package com.example.pokedex

import app.cash.turbine.test
import com.example.pokedex.data.db.NoteDao
import com.example.pokedex.data.db.NoteEntity
import com.example.pokedex.data.preferences.AppPreferences
import com.example.pokedex.ui.viewmodel.NoteViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var noteDao: NoteDao
    private lateinit var preferences: AppPreferences
    private lateinit var viewModel: NoteViewModel

    private val profileId = 1L

    @Before
    fun setup() {
        noteDao = mockk(relaxed = true)
        preferences = mockk {
            every { activeProfileId } returns flowOf(profileId)
        }
        viewModel = NoteViewModel(noteDao, preferences)
    }

    @Test
    fun `getNotesForPokemon returns notes from dao filtered by profile`() = runTest {
        val notes = listOf(
            NoteEntity(id = 1L, pokemonId = 25, pokemonName = "pikachu", text = "My note", profileId = profileId)
        )
        every { noteDao.getNotesForPokemon(25, profileId) } returns flowOf(notes)

        viewModel.getNotesForPokemon(25).test {
            assertEquals(1, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getAllNotes returns all notes for active profile`() = runTest {
        val notes = listOf(
            NoteEntity(id = 1L, pokemonId = 1, pokemonName = "bulbasaur", text = "Note 1", profileId = profileId),
            NoteEntity(id = 2L, pokemonId = 4, pokemonName = "charmander", text = "Note 2", profileId = profileId)
        )
        every { noteDao.getAllNotes(profileId) } returns flowOf(notes)

        viewModel.getAllNotes().test {
            assertEquals(2, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addNote inserts note with correct data and active profileId`() = runTest {
        viewModel.addNote(pokemonId = 1, pokemonName = "bulbasaur", text = "Cool pokemon!")
        advanceUntilIdle()

        coVerify {
            noteDao.insert(match {
                it.pokemonId == 1 &&
                        it.pokemonName == "bulbasaur" &&
                        it.text == "Cool pokemon!" &&
                        it.profileId == profileId
            })
        }
    }

    @Test
    fun `addNote with blank text does not insert`() = runTest {
        viewModel.addNote(pokemonId = 1, pokemonName = "bulbasaur", text = "   ")
        advanceUntilIdle()

        coVerify(exactly = 0) { noteDao.insert(any()) }
    }

    @Test
    fun `addNote trims whitespace before saving`() = runTest {
        viewModel.addNote(pokemonId = 1, pokemonName = "bulbasaur", text = "  My note  ")
        advanceUntilIdle()

        coVerify { noteDao.insert(match { it.text == "My note" }) }
    }

    @Test
    fun `deleteNote calls dao deleteById with correct id`() = runTest {
        viewModel.deleteNote(noteId = 42L)
        advanceUntilIdle()

        coVerify { noteDao.deleteById(42L) }
    }

    @Test
    fun `updateNote calls dao update with trimmed new text`() = runTest {
        val original = NoteEntity(id = 1L, pokemonId = 1, pokemonName = "bulbasaur", text = "Old", profileId = profileId)

        viewModel.updateNote(note = original, newText = "  New text  ")
        advanceUntilIdle()

        coVerify { noteDao.update(match { it.id == 1L && it.text == "New text" }) }
    }

    @Test
    fun `updateNote with blank text does not update`() = runTest {
        val original = NoteEntity(id = 1L, pokemonId = 1, pokemonName = "bulbasaur", text = "Old", profileId = profileId)

        viewModel.updateNote(note = original, newText = "   ")
        advanceUntilIdle()

        coVerify(exactly = 0) { noteDao.update(any()) }
    }
}