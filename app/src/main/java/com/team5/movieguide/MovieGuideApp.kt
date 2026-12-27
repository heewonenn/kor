package com.team5.movieguide

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.Room
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.team5.movieguide.data.local.AppDatabase
import com.team5.movieguide.data.remote.NetworkModule
import com.team5.movieguide.data.remote.NetworkResult
import com.team5.movieguide.data.repository.MovieRepository
import com.team5.movieguide.data.repository.MovieRepositoryImpl
import com.team5.movieguide.data.streaming.ActorInfo
import com.team5.movieguide.data.streaming.DownloadManagerStore
import com.team5.movieguide.data.streaming.StreamingCatalog
import com.team5.movieguide.data.streaming.TrailerItem
import com.team5.movieguide.data.streaming.UserPreferencesStore

/**
 * Простой DI-контейнер приложения.
 * Владелец: Участник 4 (Architecture / QA).
 */
class AppContainer(application: Application, val suffix: String, user: FirebaseUser?) {
    private val apiService by lazy { NetworkModule.createApiService() }
    private val database by lazy {
        if (suffix.isEmpty()) AppDatabase.getInstance(application)
        else Room.databaseBuilder(application, AppDatabase::class.java, "movie_guide$suffix.db").build()
    }

    val movieRepository: MovieRepository by lazy {
        MovieRepositoryImpl(
            api = apiService,
            dao = database.movieDao()
        )
    }

    val userPreferences: UserPreferencesStore by lazy {
        UserPreferencesStore(
            application, suffix, user?.displayName ?: user?.email?.substringBefore('@') ?: "Гость",
            user?.email.orEmpty()
        )
    }

    val downloadManager: DownloadManagerStore by lazy {
        DownloadManagerStore(application, suffix)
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

    /**
     * Загружает официальные встроенные трейлеры фильма из Kinopoisk API (/api/v2.2/films/{id}/videos).
     */
    suspend fun fetchTrailers(movieId: Int): List<TrailerItem> {
        return when (val res = NetworkModule.safeApiCall { apiService.getMovieVideos(movieId) }) {
            is NetworkResult.Success -> {
                res.data.items.orEmpty()
                    .mapNotNull { dto ->
                        val embed = dto.toEmbedUrl() ?: return@mapNotNull null
                        TrailerItem(
                            name = dto.name?.takeIf { it.isNotBlank() } ?: "Трейлер",
                            embedUrl = embed,
                            site = dto.site.orEmpty()
                        )
                    }
                    .sortedBy { item ->
                        val isKp = item.site.equals("KINOPOISK_WIDGET", ignoreCase = true)
                        val isMainTrailer = item.name.contains("трейлер", ignoreCase = true)
                        when {
                            isKp && isMainTrailer -> 0
                            isKp -> 1
                            isMainTrailer -> 2
                            else -> 3
                        }
                    }
                    .take(6)
            }
            is NetworkResult.Error -> emptyList()
        }
    }
}

class MovieGuideApp : Application() {
    private val guest by lazy { AppContainer(this, "", null) }
    val container: AppContainer get() = active ?: guest
    private var active by mutableStateOf<AppContainer?>(null)
    val auth by lazy {
        FirebaseApp.initializeApp(this)?.let { FirebaseAuth.getInstance(it).apply { setLanguageCode("ru") } }
    }

    internal val session by lazy { auth?.let { AccountSession(it, ::syncAccount) } }

    fun syncAccount() {
        val user = auth?.currentUser?.takeIf { it.isEmailVerified }
        val suffix = accountSuffix(if (user == null) "" else FirebaseApp.getInstance().options.applicationId, user?.uid)
        if (active?.suffix == suffix) return
        active = if (user == null) guest else AppContainer(this, suffix, user)
    }

    override fun onCreate() {
        super.onCreate()
        syncAccount()
        auth?.addAuthStateListener { syncAccount() }
    }
}
