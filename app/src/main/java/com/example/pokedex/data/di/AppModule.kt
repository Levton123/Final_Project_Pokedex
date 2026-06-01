package com.example.pokedex.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.work.WorkManager
import com.example.pokedex.data.api.PokemonApiService
import com.example.pokedex.data.db.CachedPokemonDao
import com.example.pokedex.data.db.FavouriteDao
import com.example.pokedex.data.db.NoteDao
import com.example.pokedex.data.db.PokedexDatabase
import com.example.pokedex.data.db.UserProfileDao
import com.example.pokedex.data.db.ViewHistoryDao
import com.example.pokedex.data.repository.FavouriteRepository
import com.example.pokedex.data.repository.FavouriteRepositoryImpl
import com.example.pokedex.data.repository.PokemonRepository
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindFavouriteRepository(impl: FavouriteRepositoryImpl): FavouriteRepository

    companion object {

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_profiles` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`name` TEXT NOT NULL, " +
                            "`avatarEmoji` TEXT NOT NULL DEFAULT '👤', " +
                            "`createdAt` INTEGER NOT NULL DEFAULT 0)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_favourites_profileId_pokemonId` " +
                            "ON `favourites` (`profileId`, `pokemonId`)"
                )
            }
        }

        @Provides
        @Singleton
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides
        @Singleton
        fun provideJson(): Json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        @Provides
        @Singleton
        fun provideOkHttpClient(): OkHttpClient {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            return OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
        }

        @Provides
        @Singleton
        fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
            Retrofit.Builder()
                .baseUrl("https://pokeapi.co/api/v2/")
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()

        @Provides
        @Singleton
        fun providePokemonApiService(retrofit: Retrofit): PokemonApiService =
            retrofit.create(PokemonApiService::class.java)

        @Provides
        @Singleton
        fun provideDatabase(@ApplicationContext context: Context): PokedexDatabase =
            Room.databaseBuilder(
                context,
                PokedexDatabase::class.java,
                "pokedex.db"
            )
                .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
                .build()

        @Provides
        @Singleton
        fun provideFavouriteDao(database: PokedexDatabase): FavouriteDao =
            database.favouriteDao()

        @Provides
        @Singleton
        fun provideViewHistoryDao(database: PokedexDatabase): ViewHistoryDao =
            database.viewHistoryDao()

        @Provides
        @Singleton
        fun provideNoteDao(database: PokedexDatabase): NoteDao =
            database.noteDao()

        @Provides
        @Singleton
        fun provideCachedPokemonDao(database: PokedexDatabase): CachedPokemonDao =
            database.cachedPokemonDao()

        @Provides
        @Singleton
        fun provideUserProfileDao(database: PokedexDatabase): UserProfileDao =
            database.userProfileDao()

        @Provides
        @Singleton
        fun providePokemonRepository(
            apiService: PokemonApiService,
            cachedPokemonDao: CachedPokemonDao,
            json: Json
        ): PokemonRepository = PokemonRepository(apiService, cachedPokemonDao, json)

        @Provides
        @Singleton
        fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
            WorkManager.getInstance(context)
    }
}