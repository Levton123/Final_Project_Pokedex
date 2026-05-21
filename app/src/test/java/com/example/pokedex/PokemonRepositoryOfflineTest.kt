package com.example.pokedex

import com.example.pokedex.data.db.CachedPokemonDao
import com.example.pokedex.data.db.CachedPokemonDetailEntity
import com.example.pokedex.data.db.CachedPokemonEntity
import com.example.pokedex.data.model.PokemonDetail
import com.example.pokedex.data.model.PokemonListItem
import com.example.pokedex.data.model.PokemonListResponse
import com.example.pokedex.data.model.PokemonSprites
import com.example.pokedex.data.model.PokemonTypeSlot
import com.example.pokedex.data.model.PokemonType
import com.example.pokedex.data.model.PokemonAbilitySlot
import com.example.pokedex.data.model.PokemonAbility
import com.example.pokedex.data.model.PokemonStat
import com.example.pokedex.data.model.StatInfo
import com.example.pokedex.data.api.PokemonApiService
import com.example.pokedex.data.repository.PokemonRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PokemonRepositoryOfflineTest {

    private lateinit var apiService: PokemonApiService
    private lateinit var dao: CachedPokemonDao
    private lateinit var json: Json
    private lateinit var repository: PokemonRepository

    private val freshTimestamp = System.currentTimeMillis()
    private val staleTimestamp = System.currentTimeMillis() - (4 * 60 * 60 * 1000L)

    @Before
    fun setup() {
        apiService = mockk()
        dao = mockk(relaxed = true)
        json = Json { ignoreUnknownKeys = true }
        repository = PokemonRepository(apiService, dao, json)
    }

    @Test
    fun `getPokemonList returns cache when fresh`() = runTest {
        val cachedEntities = listOf(
            CachedPokemonEntity(1, "bulbasaur", "https://pokeapi.co/api/v2/pokemon/1/", freshTimestamp)
        )
        coEvery { dao.getListCacheTimestamp() } returns freshTimestamp
        coEvery { dao.getAllCached() } returns cachedEntities

        val result = repository.getPokemonList()

        assertTrue(result.isSuccess)
        assertEquals("bulbasaur", result.getOrNull()?.first()?.name)
        coVerify(exactly = 0) { apiService.getPokemonList(any(), any()) }
    }

    @Test
    fun `getPokemonList fetches network when cache is empty`() = runTest {
        val networkItems = listOf(PokemonListItem("charmander", "https://pokeapi.co/api/v2/pokemon/4/"))
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } returns PokemonListResponse(1, null, null, networkItems)

        val result = repository.getPokemonList()

        assertTrue(result.isSuccess)
        assertEquals("charmander", result.getOrNull()?.first()?.name)
        coVerify { dao.clearList() }
        coVerify { dao.insertAll(any()) }
    }

    @Test
    fun `getPokemonList returns stale cache on network error`() = runTest {
        val staleEntities = listOf(
            CachedPokemonEntity(1, "squirtle", "https://pokeapi.co/api/v2/pokemon/7/", staleTimestamp)
        )
        coEvery { dao.getListCacheTimestamp() } returns staleTimestamp
        coEvery { dao.getAllCached() } returns staleEntities
        coEvery { apiService.getPokemonList(any(), any()) } throws Exception("No network")

        val result = repository.getPokemonList()


        assertTrue(result.isSuccess)
        assertEquals("squirtle", result.getOrNull()?.first()?.name)
    }

    @Test
    fun `getPokemonList returns failure when no cache and no network`() = runTest {
        coEvery { dao.getListCacheTimestamp() } returns null
        coEvery { dao.getAllCached() } returns emptyList()
        coEvery { apiService.getPokemonList(any(), any()) } throws Exception("No network")

        val result = repository.getPokemonList()

        assertTrue(result.isFailure)
    }

    @Test
    fun `getPokemonList with forceRefresh bypasses TTL and calls network`() = runTest {
        val networkItems = listOf(PokemonListItem("pikachu", "https://pokeapi.co/api/v2/pokemon/25/"))
        coEvery { apiService.getPokemonList(any(), any()) } returns PokemonListResponse(1, null, null, networkItems)

        val result = repository.getPokemonList(forceRefresh = true)

        assertTrue(result.isSuccess)
        coVerify { apiService.getPokemonList(any(), any()) }
    }

    @Test
    fun `getPokemonDetail returns fresh Room cache without network call`() = runTest {
        val cachedDetail = CachedPokemonDetailEntity(
            pokemonId = 1,
            name = "bulbasaur",
            height = 7,
            weight = 69,
            frontDefaultSprite = null,
            frontShinySprite = null,
            officialArtworkSprite = null,
            typesJson = "[\"grass\"]",
            abilitiesJson = "[{\"name\":\"overgrow\",\"isHidden\":false}]",
            statsJson = "[{\"name\":\"hp\",\"baseStat\":45}]",
            cachedAt = freshTimestamp
        )
        coEvery { dao.getDetail(1) } returns cachedDetail

        val result = repository.getPokemonDetail(1)

        assertTrue(result.isSuccess)
        assertEquals("bulbasaur", result.getOrNull()?.name)
        coVerify(exactly = 0) { apiService.getPokemonDetail(any()) }
    }

    @Test
    fun `searchPokemon filters cached list by name`() = runTest {
        val cachedEntities = listOf(
            CachedPokemonEntity(1, "bulbasaur", "https://pokeapi.co/api/v2/pokemon/1/", freshTimestamp),
            CachedPokemonEntity(4, "charmander", "https://pokeapi.co/api/v2/pokemon/4/", freshTimestamp),
            CachedPokemonEntity(7, "squirtle", "https://pokeapi.co/api/v2/pokemon/7/", freshTimestamp)
        )
        coEvery { dao.getAllCached() } returns cachedEntities

        val result = repository.searchPokemon("char")

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("charmander", result.getOrNull()?.first()?.name)
    }
}