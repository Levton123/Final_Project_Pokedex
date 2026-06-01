package com.example.pokedex.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.data.db.CachedPokemonDao
import com.example.pokedex.data.db.FavouriteEntity
import com.example.pokedex.data.model.PokemonListItem
import com.example.pokedex.data.preferences.AppPreferences
import com.example.pokedex.data.preferences.SortOrder
import com.example.pokedex.data.repository.FavouriteRepository
import com.example.pokedex.data.repository.PokemonRepository
import com.example.pokedex.data.repository.StatData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class PokemonListViewModel @Inject constructor(
    private val pokemonRepository: PokemonRepository,
    private val favouriteRepository: FavouriteRepository,
    private val appPreferences: AppPreferences,
    private val cachedPokemonDao: CachedPokemonDao,
    private val json: Json,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _refreshTrigger = MutableStateFlow(0)
    private val _prefetchDone = MutableStateFlow(0)

    private val debouncedQuery = _searchQuery
        .debounce(300)
        .distinctUntilChanged()

    private val rawPokemonListFlow = combine(debouncedQuery, _refreshTrigger) { query, _ -> query }
        .flatMapLatest { query ->
            flow {
                emit(PokemonListLoadState.Loading)
                val result = withContext(dispatcher) {
                    if (query.isBlank()) pokemonRepository.getPokemonList()
                    else pokemonRepository.searchPokemon(query)
                }
                result.fold(
                    onSuccess = { list ->
                        if (list.isEmpty()) emit(PokemonListLoadState.Empty)
                        else emit(PokemonListLoadState.Success(list, query))
                    },
                    onFailure = { error ->
                        emit(PokemonListLoadState.Failure(error.message ?: "Unknown error"))
                    }
                )
            }
        }
        .shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

    private val favouritesFlow = favouriteRepository.favouriteIds
        .onStart { emit(emptyList()) }
        .map { it.toSet() }

    val favourites: StateFlow<Set<Int>> = favouriteRepository.favouriteIds
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val favouritesList: StateFlow<List<FavouriteEntity>> = favouriteRepository.favourites
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val uiState: StateFlow<PokemonListUiState> = combine(
        rawPokemonListFlow,
        favouritesFlow,
        appPreferences.sortOrder,
        _prefetchDone
    ) { listState, favs, sortOrder, _ ->
        when (listState) {
            is PokemonListLoadState.Loading -> PokemonListUiState.Loading
            is PokemonListLoadState.Empty -> PokemonListUiState.Empty
            is PokemonListLoadState.Failure -> PokemonListUiState.Error(listState.message)
            is PokemonListLoadState.Success -> {
                val sorted = sortList(listState.list, sortOrder)
                PokemonListUiState.Success(
                    pokemonList = sorted,
                    searchQuery = listState.query,
                    favourites = favs
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PokemonListUiState.Loading)

    init {
        viewModelScope.launch {
            combine(
                rawPokemonListFlow.filterIsInstance<PokemonListLoadState.Success>(),
                appPreferences.sortOrder
            ) { listState, sortOrder -> listState to sortOrder }
                .distinctUntilChanged { old, new ->
                    old.second == new.second && old.first.list.size == new.first.list.size
                }
                .collect { (listState, sortOrder) ->
                    if (sortOrder != SortOrder.BY_ID && sortOrder != SortOrder.BY_NAME) {
                        prefetchMissingDetails(listState.list)
                    }
                }
        }
    }

    private suspend fun prefetchMissingDetails(list: List<PokemonListItem>) {
        withContext(dispatcher) {
            val missing = list.filter { cachedPokemonDao.getDetail(it.id) == null }
            if (missing.isEmpty()) return@withContext
            missing.forEach { pokemon ->
                pokemonRepository.getPokemonDetail(pokemon.id)
            }
        }
        _prefetchDone.value++
    }

    private suspend fun sortList(list: List<PokemonListItem>, sortOrder: SortOrder): List<PokemonListItem> {
        return when (sortOrder) {
            SortOrder.BY_ID -> list.sortedBy { it.id }
            SortOrder.BY_NAME -> list.sortedBy { it.name }
            else -> {
                val statName = when (sortOrder) {
                    SortOrder.BY_HP -> "hp"
                    SortOrder.BY_ATTACK -> "attack"
                    SortOrder.BY_DEFENSE -> "defense"
                    SortOrder.BY_SPECIAL_ATTACK -> "special-attack"
                    SortOrder.BY_SPECIAL_DEFENSE -> "special-defense"
                    SortOrder.BY_SPEED -> "speed"
                    else -> return list.sortedBy { it.id }
                }
                val statMap = withContext(dispatcher) {
                    list.mapNotNull { pokemon ->
                        val detail = cachedPokemonDao.getDetail(pokemon.id)
                        if (detail != null) {
                            try {
                                val stats = json.decodeFromString<List<StatData>>(detail.statsJson)
                                val value = stats.find { it.name == statName }?.baseStat ?: 0
                                pokemon.id to value
                            } catch (e: Exception) {
                                null
                            }
                        } else null
                    }.toMap()
                }
                list.sortedWith(compareByDescending<PokemonListItem> {
                    statMap.containsKey(it.id)
                }.thenByDescending {
                    statMap[it.id] ?: 0
                })
            }
        }
    }

    fun onEvent(event: PokemonListEvent) {
        when (event) {
            is PokemonListEvent.Search -> _searchQuery.value = event.query
            is PokemonListEvent.Retry -> _refreshTrigger.value++
            is PokemonListEvent.Refresh -> {
                _searchQuery.value = ""
                _refreshTrigger.value++
            }
            is PokemonListEvent.AddFavourite -> addFavourite(event.pokemonId, event.pokemonName)
            is PokemonListEvent.RemoveFavourite -> removeFavourite(event.pokemonId)
        }
    }

    private fun addFavourite(pokemonId: Int, pokemonName: String) {
        viewModelScope.launch {
            withContext(dispatcher) { favouriteRepository.addFavourite(pokemonId, pokemonName) }
        }
    }

    private fun removeFavourite(pokemonId: Int) {
        viewModelScope.launch {
            withContext(dispatcher) { favouriteRepository.removeFavourite(pokemonId) }
        }
    }

    private sealed interface PokemonListLoadState {
        data object Loading : PokemonListLoadState
        data object Empty : PokemonListLoadState
        data class Success(
            val list: List<PokemonListItem>,
            val query: String
        ) : PokemonListLoadState
        data class Failure(val message: String) : PokemonListLoadState
    }
}

sealed interface PokemonListEvent {
    data class Search(val query: String) : PokemonListEvent
    data object Retry : PokemonListEvent
    data object Refresh : PokemonListEvent
    data class AddFavourite(val pokemonId: Int, val pokemonName: String) : PokemonListEvent
    data class RemoveFavourite(val pokemonId: Int) : PokemonListEvent
}