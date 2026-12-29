# KÖR — MovieGuide

**KÖR** — **Kotlin + Jetpack Compose** негізінде жасалған фильмдер мен сериалдар анықтамалығы (Android командалық жобасы). Қосымша **MVVM + Offline-first** архитектурасымен, **Kinopoisk Unofficial API** интеграциясымен, **Room** жергілікті кэшімен, **Media3 ExoPlayer** бейне ойнатқышымен және **Firebase Auth** аккаунт жүйесімен жұмыс істейді.

> Командалық жоба · Astana International University · 2026

---

## Негізгі мүмкіндіктер

- **Жаңа фильмдер лентасы** — Kinopoisk API арқылы өзекті фильмдерді жүктеу және Room дерекқорына автоматты кэштеу.
- **Offline-first режимі** — интернет болмағанда (немесе авиарежимде) қосымша құламайды, офлайн-баннермен бірге сақталған Room кэшін көрсетеді және жеке тізімге қолжетімділік сақталады.
- **`debounce` арқылы іздеу** — `debounce(500)` → `distinctUntilChanged()` → `flatMapLatest` реактивті тізбегі және офлайн кезде Room кэшінен іздеу (offline fallback).
- **Фильм карточкасы және жеке баға (1–10)** — толық сипаттама, актёрлер құрамы, «Моё» (Watchlist) тізіміне сақтау, `1..10` аралығында жеке баға қою және бағаны өшіру.
- **Ойнатқыш (Media3 ExoPlayer)** — ресми трейлерлер мен офлайн демо-видеоны ойнату, субтитрлер, X-Ray және Watch Party экраны.
- **Аккаунттар және деректерді оқшаулау** — Firebase Auth арқылы кіру/тіркелу (міндетті емес, толығырақ: [FIREBASE.md](FIREBASE.md)); конфигурация қосылғанда Room, баптаулар және жүктеулер әр аккаунт үшін бөлек сақталады.
- **Адаптивті интерфейс** — жарық және қараңғы тақырыптар (Burgundy / Rose / Ink / Ivory), `GridCells.Adaptive(150.dp)` адаптивті торы (`360 dp` және landscape режимінде тексерілген).

---

## Технологиялық стек

| Санат | Технологиялар |
| :--- | :--- |
| **Тіл және SDK** | Kotlin 2.0.21, Android 7.0+ (`minSdk 24`), `compileSdk` / `targetSdk 35` |
| **UI** | Jetpack Compose, Material 3, Navigation Compose, Coil |
| **Архитектура және асинхрондылық** | MVVM, Repository (Offline-first), Kotlin Coroutines, `StateFlow` / `Flow` |
| **Желі (Network)** | Retrofit 2, OkHttp 4 (15 сек. таймаут, `X-API-KEY` үшін `redactHeader`), Gson |
| **Жергілікті дерекқор** | Room + SQLite (`cached_movies`, `user_movies`, `@Transaction`), KSP |
| **Медиа және Auth** | AndroidX Media3 (ExoPlayer), Firebase Auth (опционалды) |
| **QA және профилдеу** | JUnit 4, MockK, `kotlinx-coroutines-test`, LeakCanary, Android Profiler |

---

## MVVM және Offline-first архитектурасы

```text
UI (Jetpack Compose)
   ↓  StateFlow<UiState<T>> жазылымы
ViewModel (Feed / Search / Detail / Watchlist)
   ↓
Repository (MovieRepositoryImpl)
   ├──► Room (cached_movies + user_movies)  ← Single Source of Truth
   └──► Kinopoisk API (Retrofit + OkHttp)   ← Room кэшін жаңартады
```

- **UI желіге тікелей шықпайды** — барлық деректер `Repository` және `ViewModel` арқылы өтеді.
- Экран күйлері `sealed interface UiState<out T>` (`Loading`, `Success(data, isOffline)`, `Empty`, `Error`) арқылы бірыңғай басқарылады.
- `SearchViewModel` ішінде `debounce(500)` → `map { it.trim() }` → `distinctUntilChanged()` → `flatMapLatest` тізбегі артық HTTP-сұраныстарды азайтып, ескірген сұраныстарды автоматты тоқтатады.

---

## Команда және модульдер

| Қатысушы | Рөлі | Жауапты модулі |
| :--- | :--- | :--- |
| **Мұқаш Сабина** | UI / UX | Jetpack Compose, Material 3 тақырыбы, экрандар (`ui/`), навигация, адаптивті тор |
| **Мейрамгазинова Гульназ** | Network / API | Kinopoisk API (`data/remote/`), Retrofit/OkHttp, HTTP қателерін өңдеу, ExoPlayer және трейлерлер |
| **Мейрам Гульназ** | Room / Database | `AppDatabase`, `MovieDao`, `cached_movies` және `user_movies` кестелері (`data/local/`), Firebase Auth |
| **Манарбек Айдана** | Architecture / QA / Team Lead | MVVM, `MovieRepositoryImpl`, `ViewModel` (`domain/`, `data/repository/`, `presentation/`), JUnit тесттері (`app/src/test/`), LeakCanary/Memory Profiler, PR-ревью және APK құрастыру |

---

## Жобаны іске қосу және құрастыру

### 1. Репозиторийді клондау
```bash
git clone https://github.com/heewonenn/kor.git
cd kor
```

### 2. Kinopoisk API кілтін қосу
Жоба түбіріндегі `local.properties` файлына API кілтін қосыңыз (файл `.gitignore` ішінде, GitHub-қа жүктелмейді):
```properties
KINOPOISK_API_KEY=сіздің_kinopoiskapiunofficial_tech_кілтіңіз
```

> **Опционалды (Firebase Auth):** авторизацияны қосу үшін [FIREBASE.md](FIREBASE.md) нұсқаулығы бойынша `app/google-services.json` файлын қосыңыз. Бұл файлсыз қосымша қонақ режимінде толық жиналып, жұмыс істейді.

### 3. Тесттерді іске қосу және APK құрастыру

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

Дайын APK файлы `app/build/outputs/apk/debug/app-debug.apk` жолында сақталады.

---

## Тестілеу және жады профилі (QA)

- **JUnit тесттері:** `14/14` тест сәтті өтті:
  - `SearchDebounceTest` — іздеудегі `debounce(500)` логикасын тексеру;
  - `MovieRepositoryTest` — лентаны кэштеу, офлайн-қателерді құламай өңдеу, іздеу мен детальдардың offline fallback-і, `1..10` баға валидациясы, бетбелгіні өшіргенде бағаның сақталуы;
  - `FeedAndWatchlistViewModelTest` — `UiState.Success(isOffline = true)` / `UiState.Error` күйлері және Watchlist сүзгілері;
  - `AccountPolicyTest` — аккаунт деректерін оқшаулау және құпиясөз талаптарын тексеру.
- **Жады профилі (`Medium_Phone` эмуляторы):**
  - LeakCanary: **0 Distinct Leaks**;
  - `Total PSS`: **131 МБ**;
  - `Java Heap`: **15,3 МБ**;
  - `Activities`: **1** (Single-Activity архитектурасы).
