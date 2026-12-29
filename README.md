# KÖR — MovieGuide

**KÖR** — командное Android-приложение (справочник фильмов и сериалов) на **Kotlin + Jetpack Compose** с архитектурой **MVVM + Offline-first**, интеграцией **Kinopoisk Unofficial API**, локальным кэшем **Room**, встроенным плеером **Media3 ExoPlayer** и поддержкой аккаунтов **Firebase Auth**.

> Учебный командный проект · Astana International University · 2026

---

## Основные возможности

- **Лента новинок и подборок** — загрузка актуальных фильмов через Kinopoisk API с автоматическим кэшированием в Room.
- **Offline-first режим** — при отсутствии интернета (или в авиарежиме) приложение не падает, показывает кэшированную ленту с офлайн-баннером и сохраняет доступ к личному списку и оценкам.
- **Поиск с `debounce`** — реактивный поиск (`debounce(500)` → `distinctUntilChanged()` → `flatMapLatest`) с fallback на локальный кэш Room при офлайне.
- **Карточка фильма и личные оценки (1–10)** — подробное описание, актёрский состав, добавление в «Моё» (Watchlist), выставление и сброс личной оценки с валидацией диапазона `1..10`.
- **Видеоплеер (Media3 ExoPlayer)** — воспроизведение официальных трейлеров и встроенного офлайн демо-видео, субтитры, X-Ray и экран Watch Party.
- **Аккаунты и изоляция данных** — вход/регистрация через Firebase Auth (опционально, см. [FIREBASE.md](FIREBASE.md)); при подключении конфигурации данные Room, настроек и загрузок изолируются по аккаунту.
- **Адаптивный UI** — светлая и тёмная темы (Burgundy / Rose / Ink / Ivory), `GridCells.Adaptive(150.dp)`, проверка на узких экранах (`360 dp`) и в landscape-ориентации.

---

## Технологический стек

| Категория | Технологии |
| :--- | :--- |
| **Язык и SDK** | Kotlin 2.0.21, Android 7.0+ (`minSdk 24`), `compileSdk` / `targetSdk 35` |
| **UI** | Jetpack Compose, Material 3, Navigation Compose, Coil |
| **Архитектура и асинхронность** | MVVM, Repository (Offline-first), Kotlin Coroutines, `StateFlow` / `Flow` |
| **Сеть** | Retrofit 2, OkHttp 4 (таймаут 15 сек., `redactHeader` для `X-API-KEY`), Gson |
| **Локальная БД** | Room + SQLite (`cached_movies`, `user_movies`, `@Transaction`), KSP |
| **Медиа и Auth** | AndroidX Media3 (ExoPlayer), Firebase Auth (опционально) |
| **QA и профилирование** | JUnit 4, MockK, `kotlinx-coroutines-test`, LeakCanary, Android Profiler |

---

## Архитектура (MVVM + Offline-first)

```text
UI (Jetpack Compose)
   ↓  подписка на StateFlow<UiState<T>>
ViewModel (Feed / Search / Detail / Watchlist)
   ↓
Repository (MovieRepositoryImpl)
   ├──► Room (cached_movies + user_movies)  ← Single Source of Truth
   └──► Kinopoisk API (Retrofit + OkHttp)   ← обновляет кэш Room
```

- UI никогда не обращается к сети напрямую.
- Состояния экранов унифицированы через `sealed interface UiState<out T>` (`Loading`, `Success(data, isOffline)`, `Empty`, `Error`).
- В `SearchViewModel` используется цепочка `debounce(500)` → `map { it.trim() }` → `distinctUntilChanged()` → `flatMapLatest`, чтобы не отправлять лишние запросы при быстром вводе и отменять устаревшие.

---

## Команда и распределение модулей

| Участник | Роль | Зона ответственности |
| :--- | :--- | :--- |
| **Мұқаш Сабина** | UI / UX | Jetpack Compose, Material 3 тема, экраны (`ui/`), навигация, адаптивная сетка |
| **Мейрамгазинова Гульназ** | Network / API | Kinopoisk API (`data/remote/`), Retrofit/OkHttp, обработка HTTP-ошибок, ExoPlayer и трейлеры |
| **Мейрам Гульназ** | Room / Database | `AppDatabase`, `MovieDao`, сущности `cached_movies` и `user_movies` (`data/local/`), Firebase Auth |
| **Манарбек Айдана** | Architecture / QA / Team Lead | MVVM, `MovieRepositoryImpl`, `ViewModel` (`domain/`, `data/repository/`, `presentation/`), JUnit-тесты (`app/src/test/`), LeakCanary/Memory Profiler, PR-ревью и сборка APK |

---

## Запуск и сборка проекта

### 1. Клонирование
```bash
git clone https://github.com/heewonenn/kor.git
cd kor
```

### 2. Настройка API-ключа Kinopoisk
Создайте или отредактируйте файл `local.properties` в корне проекта (он добавлен в `.gitignore` и не попадает в репозиторий):
```properties
KINOPOISK_API_KEY=ваш_ключ_с_kinopoiskapiunofficial_tech
```

> **Опционально (Firebase Auth):** для включения авторизации добавьте `app/google-services.json` по инструкции в [FIREBASE.md](FIREBASE.md). Без этого файла проект полностью собирается и работает в гостевом режиме.

### 3. Сборка APK и запуск тестов

**Windows (PowerShell / CMD):**
```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

**macOS / Linux:**
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Готовый APK сохраняется по пути `app/build/outputs/apk/debug/app-debug.apk`.

---

## Тестирование и качество (QA)

- **Unit-тесты:** `14/14` JUnit-тестов проходят успешно:
  - `SearchDebounceTest` — проверка `debounce(500)` в поиске;
  - `MovieRepositoryTest` — кэширование ленты, офлайн-ошибки без краша, fallback поиска и деталей, валидация оценки `1..10`, сохранение оценки при снятии закладки;
  - `FeedAndWatchlistViewModelTest` — состояния `UiState.Success(isOffline = true)` / `UiState.Error` и фильтры Watchlist;
  - `AccountPolicyTest` — изоляция хранилища по аккаунту и проверка сложности пароля.
- **Профиль памяти (эмулятор `Medium_Phone`):**
  - LeakCanary: **0 Distinct Leaks**;
  - `Total PSS`: **131 МБ**;
  - `Java Heap`: **15,3 МБ**;
  - `Activities`: **1** (Single-Activity архитектура).
