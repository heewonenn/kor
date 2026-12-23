package com.team5.movieguide

import android.app.Application
import com.team5.movieguide.data.local.AppDatabase
import com.team5.movieguide.data.remote.NetworkModule
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.data.repository.MovieRepositoryImpl

/**
 * Простой DI-контейнер приложения.
 * Владелец: Участник 4 (Architecture / QA).
 */
class AppContainer(application: Application) {
    private val apiService by lazy { NetworkModule.createApiService() }
    private val database by lazy { AppDatabase.getInstance(application) }

    val movieRepository: MovieRepository by lazy {
        MovieRepositoryImpl(
            api = apiService,
            dao = database.movieDao()
        )
    }
}

class MovieGuideApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
