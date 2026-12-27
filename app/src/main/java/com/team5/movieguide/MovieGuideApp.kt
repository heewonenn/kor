package com.team5.movieguide

import android.app.Application
import com.team5.movieguide.data.local.AppDatabase
import com.team5.movieguide.data.remote.NetworkModule
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.data.repository.MovieRepositoryImpl
import com.team5.movieguide.data.streaming.ActorInfo
import com.team5.movieguide.data.streaming.DownloadManagerStore
import com.team5.movieguide.data.streaming.StreamingCatalog
import com.team5.movieguide.data.streaming.UserPreferencesStore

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

    val userPreferences: UserPreferencesStore by lazy {
        UserPreferencesStore(application)
    }

    val downloadManager: DownloadManagerStore by lazy {
        DownloadManagerStore(application)
    }

    /**
     * Загружает реальный актёрский состав фильма из Kinopoisk API (/api/v1/staff)
     * для функции X-Ray на паузе (с безопасным fallback в офлайне).
     */
    suspend fun fetchActorsForXRay(movieId: Int): List<ActorInfo> {
        return when (val res = NetworkModule.safeApiCall { apiService.getMovieStaff(movieId) }) {
            is NetworkResult.Success -> {
                val actors = res.data
                    .filter { it.professionKey.equals("ACTOR", ignoreCase = true) || it.professionKey == null }
                    .take(8)
                    .mapIndexed { idx, dto ->
                        ActorInfo(
                            id = dto.staffId ?: idx,
                            name = dto.displayName(),
                            role = dto.roleDescription?.takeIf { it.isNotBlank() }
                                ?: dto.professionText?.takeIf { it.isNotBlank() }
                                ?: "Актёр",
                            photoUrl = dto.posterUrl
                        )
                    }
                actors.ifEmpty { StreamingCatalog.fallbackActors() }
            }
            is NetworkResult.Error -> StreamingCatalog.fallbackActors()
        }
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
