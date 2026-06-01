package com.example.pokedex.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavouriteEntity::class,
        ViewHistoryEntity::class,
        NoteEntity::class,
        CachedPokemonEntity::class,
        CachedPokemonDetailEntity::class,
        UserProfileEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class PokedexDatabase : RoomDatabase() {
    abstract fun favouriteDao(): FavouriteDao
    abstract fun viewHistoryDao(): ViewHistoryDao
    abstract fun noteDao(): NoteDao
    abstract fun cachedPokemonDao(): CachedPokemonDao
    abstract fun userProfileDao(): UserProfileDao
}