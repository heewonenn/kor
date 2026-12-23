# MovieGuide — Справочник фильмов и сериалов (Тема №5)

Командный Android-проект на **Kotlin + Jetpack Compose + Coroutines/Flow + Retrofit (Kinopoisk API Unofficial) + Room (Offline-first)**.

## Быстрый старт для участников команды

1. **Настройте свой Git (1 раз на компьютере)** — в терминале Android Studio укажите имя и email **от вашего аккаунта GitHub**, иначе коммиты не засчитаются в `Insights -> Contributors`:
   ```bash
   git config --global user.name "Ваш_GitHub_ник"
   git config --global user.email "ваш_email_от_github@example.com"
   ```
2. **Клонируйте репозиторий** в Android Studio:  
   `Get from VCS` -> вставьте `https://github.com/heewonenn/kor.git` -> `Clone`.
3. **Добавьте API-ключ Kinopoisk** в файл `local.properties` в корне проекта (этот файл в `.gitignore` и не попадет на GitHub):
   ```properties
   KINOPOISK_API_KEY=ваш_ключ_с_kinopoiskapiunofficial_tech
   ```
4. Нажмите **Sync Project with Gradle Files** и запустите проект.

## Распределение ролей и папок (чтобы не было конфликтов в Git)

| Роль | Папка в проекте | Основные задачи |
| :--- | :--- | :--- |
| **Участник 1 (UI)** | `app/src/main/java/com/team5/movieguide/ui/` | Экраны Новинок, Поиска, «Буду смотреть», Детали + выбор оценки 1–10, навигация, состояния Loading/Empty/Error, адаптивная верстка |
| **Участник 2 (Network)** | `app/src/main/java/com/team5/movieguide/data/remote/` | Kinopoisk API (`Retrofit`, `OkHttp`, таймауты, `X-API-KEY`), DTO-модели, безопасная обработка ошибок и пустых ответов |
| **Участник 3 (Room)** | `app/src/main/java/com/team5/movieguide/data/local/` | Таблицы `cached_movies` и `user_movies` (Watchlist + личные оценки), `MovieDao` с `Flow` и `@Transaction`, `AppDatabase` |
| **Участник 4 (Architecture / QA)** | `domain/`, `data/repository/`, `presentation/`, `app/src/test/` | Offline-first `MovieRepository`, `ViewModels`, поиск с `debounce` через `Flow`, JUnit-тесты, LeakCanary/Profiler, сборка APK и PDF-отчет |

## Правила работы с Git (обязательно для всех)

1. **В ветку `main` напрямую НЕ пушим!**
2. Перед новой задачей обновляем `main` (`Ctrl + T` / `Git -> Update Project`).
3. Создаем свою ветку от `main`: например, `feat/ui-feed`, `feat/network-api`, `feat/room-dao`, `feat/arch-tests`.
4. Делаем небольшие осмысленные коммиты (`Ctrl + K` -> `Commit and Push`).
5. Открываем **Pull Request** в `main` на GitHub — тимлид (Участник 4) проверяет и нажимает **Merge**.
