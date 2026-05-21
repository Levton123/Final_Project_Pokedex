@file:OptIn(kotlinx.serialization.InternalSerializationApi::class)

package com.example.pokedex.data.repository

import com.example.pokedex.data.api.PokemonApiService
import com.example.pokedex.data.db.CachedPokemonDao
import com.example.pokedex.data.db.CachedPokemonDetailEntity
import com.example.pokedex.data.db.CachedPokemonEntity
import com.example.pokedex.data.model.OfficialArtwork
import com.example.pokedex.data.model.OtherSprites
import com.example.pokedex.data.model.PokemonAbility
import com.example.pokedex.data.model.PokemonAbilitySlot
import com.example.pokedex.data.model.PokemonDetail
import com.example.pokedex.data.model.PokemonListItem
import com.example.pokedex.data.model.PokemonStat
import com.example.pokedex.data.model.PokemonSprites
import com.example.pokedex.data.model.PokemonType
import com.example.pokedex.data.model.PokemonTypeSlot
import com.example.pokedex.data.model.StatInfo
import com.example.pokedex.data.preferences.AppPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AbilityData(val name: String, val isHidden: Boolean)

@Serializable
data class StatData(val name: String, val baseStat: Int)

@Singleton
open class PokemonRepository @Inject constructor(
    private val apiService: PokemonApiService,
    private val cachedPokemonDao: CachedPokemonDao,
    private val json: Json
) {

    private fun isCacheExpired(cachedAt: Long, ttlMs: Long): Boolean =
        System.currentTimeMillis() - cachedAt > ttlMs

    open suspend fun getPokemonList(
        limit: Int = 151,
        offset: Int = 0,
        forceRefresh: Boolean = false
    ): Result<List<PokemonListItem>> {
        if (!forceRefresh) {
            val timestamp = cachedPokemonDao.getListCacheTimestamp()
            val cached = cachedPokemonDao.getAllCached()
            if (cached.isNotEmpty() && timestamp != null &&
                !isCacheExpired(timestamp, AppPreferences.LIST_CACHE_TTL_MS)
            ) {
                return Result.success(cached.map { it.toDomain() })
            }
            if (cached.isNotEmpty()) {
                refreshListFromNetwork(limit, offset)
                return Result.success(cachedPokemonDao.getAllCached().map { it.toDomain() })
            }
        }

        return refreshListFromNetwork(limit, offset)
            ?: run {
                val cached = cachedPokemonDao.getAllCached()
                if (cached.isNotEmpty()) Result.success(cached.map { it.toDomain() })
                else Result.failure(Exception("No internet connection and no cached data"))
            }
    }

    private suspend fun refreshListFromNetwork(limit: Int, offset: Int): Result<List<PokemonListItem>>? {
        return try {
            val response = apiService.getPokemonList(limit, offset)
            val entities = response.results.map { item ->
                CachedPokemonEntity(
                    pokemonId = item.id,
                    name = item.name,
                    url = item.url,
                    cachedAt = System.currentTimeMillis()
                )
            }
            cachedPokemonDao.clearList()
            cachedPokemonDao.insertAll(entities)
            Result.success(response.results)
        } catch (e: Exception) {
            null
        }
    }

    open suspend fun getPokemonDetail(id: Int): Result<PokemonDetail> {
        val cachedEntity = cachedPokemonDao.getDetail(id)
        if (cachedEntity != null &&
            !isCacheExpired(cachedEntity.cachedAt, AppPreferences.DETAIL_CACHE_TTL_MS)
        ) {
            return Result.success(cachedEntity.toDomain())
        }

        return try {
            val detail = apiService.getPokemonDetail(id)
            cachedPokemonDao.insertDetail(detail.toEntity())
            Result.success(detail)
        } catch (e: Exception) {
            cachedEntity?.let { Result.success(it.toDomain()) }
                ?: Result.failure(e)
        }
    }

    open suspend fun searchPokemon(query: String): Result<List<PokemonListItem>> {
        val cached = cachedPokemonDao.getAllCached()
        val allPokemon = if (cached.isNotEmpty()) {
            cached.map { it.toDomain() }
        } else {
            val result = getPokemonList()
            result.getOrNull() ?: return Result.failure(
                result.exceptionOrNull() ?: Exception("Failed to load Pokemon list")
            )
        }
        val filtered = if (query.isBlank()) allPokemon
        else allPokemon.filter { it.name.contains(query, ignoreCase = true) }
        return Result.success(filtered)
    }

    private fun CachedPokemonEntity.toDomain() = PokemonListItem(name = name, url = url)

    private fun CachedPokemonDetailEntity.toDomain(): PokemonDetail {
        val types = json.decodeFromString<List<String>>(typesJson).mapIndexed { i, typeName ->
            PokemonTypeSlot(slot = i + 1, type = PokemonType(typeName, ""))
        }
        val abilities = json.decodeFromString<List<AbilityData>>(abilitiesJson).mapIndexed { i, a ->
            PokemonAbilitySlot(slot = i + 1, ability = PokemonAbility(a.name, ""), isHidden = a.isHidden)
        }
        val stats = json.decodeFromString<List<StatData>>(statsJson).map { s ->
            PokemonStat(baseStat = s.baseStat, effort = 0, stat = StatInfo(s.name, ""))
        }
        return PokemonDetail(
            id = pokemonId,
            name = name,
            height = height,
            weight = weight,
            sprites = PokemonSprites(
                frontDefault = frontDefaultSprite,
                frontShiny = frontShinySprite,
                other = officialArtworkSprite?.let {
                    OtherSprites(officialArtwork = OfficialArtwork(it))
                }
            ),
            types = types,
            abilities = abilities,
            stats = stats
        )
    }

    private fun PokemonDetail.toEntity(): CachedPokemonDetailEntity {
        val typeNames = types.sortedBy { it.slot }.map { it.type.name }
        val abilityData = abilities.map { AbilityData(it.ability.name, it.isHidden) }
        val statData = stats.map { StatData(it.stat.name, it.baseStat) }
        return CachedPokemonDetailEntity(
            pokemonId = id,
            name = name,
            height = height,
            weight = weight,
            frontDefaultSprite = sprites.frontDefault,
            frontShinySprite = sprites.frontShiny,
            officialArtworkSprite = sprites.other?.officialArtwork?.frontDefault,
            typesJson = json.encodeToString(typeNames),
            abilitiesJson = json.encodeToString(abilityData),
            statsJson = json.encodeToString(statData),
            cachedAt = System.currentTimeMillis()
        )
    }
}