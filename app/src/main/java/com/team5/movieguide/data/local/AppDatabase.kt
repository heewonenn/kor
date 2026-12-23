package com.team5.movieguide.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.team5.movieguide.data.local.dao.MovieDao
import com.team5.movieguide.data.local.entity.CachedMovieEntity
import com.team5.movieguide.data.local.entity.UserMovieEntity

/**
 * Главный класс локальной БД Room.
 * Владелец: Участник 3 (Room).
 */
@Database(
    entities = [CachedMovieEntity::class, UserMovieEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "movie_guide.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
