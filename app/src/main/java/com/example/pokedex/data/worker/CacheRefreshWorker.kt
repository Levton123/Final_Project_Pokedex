package com.example.pokedex.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pokedex.data.repository.PokemonRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class CacheRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: PokemonRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val limit = inputData.getInt("limit", 151)
        val result = repository.getPokemonList(limit = limit, forceRefresh = true)
        return if (result.isSuccess) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}