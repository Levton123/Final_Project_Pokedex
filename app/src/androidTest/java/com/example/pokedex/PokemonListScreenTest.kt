package com.example.pokedex

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokedex.data.model.PokemonListItem
import com.example.pokedex.ui.PokemonListEvent
import com.example.pokedex.ui.PokemonListScreen
import com.example.pokedex.ui.PokemonListUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        uiState: PokemonListUiState,
        onEvent: (PokemonListEvent) -> Unit = {},
        onPokemonClick: (Int) -> Unit = {},
        onFavouritesClick: () -> Unit = {},
        onHistoryClick: () -> Unit = {},
        onSettingsClick: () -> Unit = {},
        onProfileClick: () -> Unit = {},
        onNotesClick: () -> Unit = {}
    ) {
        composeRule.setContent {
            PokemonListScreen(
                uiState = uiState,
                onEvent = onEvent,
                onPokemonClick = onPokemonClick,
                onFavouritesClick = onFavouritesClick,
                onHistoryClick = onHistoryClick,
                onSettingsClick = onSettingsClick,
                onProfileClick = onProfileClick,
                onNotesClick = onNotesClick
            )
        }
    }

    @Test
    fun loadingState_showsLoadingIndicator() {
        setContent(uiState = PokemonListUiState.Loading)
        composeRule.onNodeWithText("Loading Pokemon...").assertIsDisplayed()
    }

    @Test
    fun errorState_showsErrorMessageAndRetryButton() {
        setContent(uiState = PokemonListUiState.Error("Network error"))
        composeRule.onNodeWithText("Error: Network error").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun errorState_retryClick_triggersRetryEvent() {
        var retryClicked = false
        setContent(
            uiState = PokemonListUiState.Error("Network error"),
            onEvent = { if (it is PokemonListEvent.Retry) retryClicked = true }
        )
        composeRule.onNodeWithText("Retry").performClick()
        assertTrue(retryClicked)
    }

    @Test
    fun successState_showsPokemonNames() {
        val pokemon = listOf(
            PokemonListItem("bulbasaur", "https://pokeapi.co/api/v2/pokemon/1/"),
            PokemonListItem("ivysaur", "https://pokeapi.co/api/v2/pokemon/2/")
        )
        setContent(uiState = PokemonListUiState.Success(pokemonList = pokemon))
        composeRule.onNodeWithText("Bulbasaur").assertIsDisplayed()
        composeRule.onNodeWithText("Ivysaur").assertIsDisplayed()
    }

    @Test
    fun emptyState_showsEmptyMessage() {
        setContent(uiState = PokemonListUiState.Empty)
        composeRule.onNodeWithText("No Pokemon found").assertIsDisplayed()
    }

    @Test
    fun successState_pokemonClick_triggersNavigationWithCorrectId() {
        var clickedId = -1
        val pokemon = listOf(
            PokemonListItem("bulbasaur", "https://pokeapi.co/api/v2/pokemon/1/")
        )
        setContent(
            uiState = PokemonListUiState.Success(pokemonList = pokemon),
            onPokemonClick = { clickedId = it }
        )
        composeRule.onNodeWithText("Bulbasaur").performClick()
        assertEquals(1, clickedId)
    }
}