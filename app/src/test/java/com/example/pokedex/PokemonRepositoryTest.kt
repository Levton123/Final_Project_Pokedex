package com.example.pokedex

import com.example.pokedex.data.api.PokemonApiService
import com.example.pokedex.data.db.CachedPokemonDao
import com.example.pokedex.data.model.PokemonListResponse
import com.example.pokedex.data.repository.PokemonRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PokemonRepositoryTest {

    private lateinit var apiService: PokemonApiService
    private lateinit var dao: CachedPokemonDao
    private lateinit var json: Json
    private lateinit var repository: PokemonRepository

    @Before
    fun setup() {
        apiService = mockk()
        dao = mockk(relaxed = true)
        json = Json { ignoreUnknownKeys = true }
        repository = PokemonRepository(apiService, dao, json)
    }

    @Test
    fun `getPokemonList returns success with data from api`() = runTest {
        val items = FakePokemonRepository.defaultPokemonList()
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } returns PokemonListResponse(
            count = 3, next = null, previous = null, results = items
        )

        val result = repository.getPokemonList()

        assertTrue(result.isSuccess)
        assertEquals(3, result.getOrNull()?.size)
    }

    @Test
    fun `getPokemonList returns failure when api throws and no cache`() = runTest {
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } throws Exception("Network error")

        val result = repository.getPokemonList()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.isNotBlank() == true)
    }

    @Test
    fun `searchPokemon with blank query returns full cached list`() = runTest {
        val items = FakePokemonRepository.defaultPokemonList()
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } returns PokemonListResponse(
            count = 3, next = null, previous = null, results = items
        )
        repository.getPokemonList()

        val result = repository.searchPokemon("")

        assertTrue(result.isSuccess)
        assertEquals(3, result.getOrNull()?.size)
    }

    @Test
    fun `searchPokemon filters by name case insensitively`() = runTest {
        val items = FakePokemonRepository.defaultPokemonList()
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } returns PokemonListResponse(
            count = 3, next = null, previous = null, results = items
        )
        repository.getPokemonList()

        val result = repository.searchPokemon("BULBA")

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("bulbasaur", result.getOrNull()?.first()?.name)
    }

    @Test
    fun `searchPokemon returns empty list when no match`() = runTest {
        val items = FakePokemonRepository.defaultPokemonList()
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } returns PokemonListResponse(
            count = 3, next = null, previous = null, results = items
        )
        repository.getPokemonList()

        val result = repository.searchPokemon("zzzzz")

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()!!.isEmpty())
    }
}