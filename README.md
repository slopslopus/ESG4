# КР №4: Android-клиент системы заявок на посещение (вариант 151)

Backend — разовый снапшот ESG3 main `5007f87` (каталог `backend/`), заморожен:
ни одного изменения, клиент адаптируется. `.env` в репозиторий не входит
(только `.env.example`).

## Запуск backend

```bash
cp .env.example .env   # только если .env нет; заполнить секреты
cd backend && docker compose --env-file ../.env up -d --build --wait
curl http://localhost:8080/actuator/health   # {"status":"UP"}
```

## Сборка APK

Требуются JDK 17 и Android SDK (`ANDROID_HOME=$HOME/Library/Android/sdk`).
compileSdk — 36 (API 37 отсутствует в публичном SDK, рулинг плана Task 1).

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=$HOME/Library/Android/sdk
cd android-client && ./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Unit-тесты (JVM, 14 шт.): `./gradlew :app:testDebugUnitTest`.

## Адреса API

| Где | Base URL |
|-----|----------|
| Эмулятор (AVD) | `http://10.0.2.2:8080/api/` (debug-дефолт `VISITPASS_DEBUG_API_URL`) |
| curl со стенда / тесты | `http://localhost:8080/api/` |
| Физическое устройство | `adb reverse tcp:8080 tcp:8080`, затем в приложении тот же `10.0.2.2:8080` (перекрыть `-PVISITPASS_DEBUG_API_URL=` при сборке при необходимости) |

Release-дефолт `https://example.invalid/api/` — прод-бэкенда нет, защита идёт на debug-сборке.

## Учётные записи

Seed-админ из `.env.example`: `BOOTSTRAP_ADMIN_EMAIL=admin@example.com`
(пароль — только из локального `.env`, в репозиторий не входит).
Остальные роли (OPERATOR, VIEWER) создаются админом через экран «Пользователи»;
временный пароль нового пользователя показывается один раз на экране создания
с кнопкой копирования. При первом входе с временным паролем (`mustChangePassword`)
приложение принудительно ведёт на смену пароля.

## Структура приложения (экраны)

Все экраны — `ru.mirea.visitpass.android.ui`, 13 Activity в манифесте:

- `LoginActivity` — вход (email/пароль, `clientType:"NATIVE"`).
- `ChangePasswordActivity` — смена пароля (старый/новый/повтор, политика 8+/буква/цифра).
- `MainMenuActivity` — меню, гейты по ролям (Пользователи/Аудит только ADMIN).
- `AnalyticsActivity` — 8 блоков `/analytics/summary`.
- `RequestListActivity` — список заявок (фильтр 10 параметров, пагинация size 20, мультивыбор bulk, CSV-кнопки).
- `RequestCardActivity` — карточка (поля, архив/восстановление, permanent, блок заметок).
- `RequestFormActivity` — создание/правка (спиннер сотрудников с backend, валидация).
- `EmployeeListActivity` / `EmployeeFormActivity` — справочник сотрудников (CRUD + enable/disable, ADMIN).
- `CsvActivity` — импорт (preview -> CREATE_ONLY/UPSERT) и экспорт через SAF.
- `UserListActivity` / `UserFormActivity` — пользователи (ADMIN).
- `AuditActivity` — аудит (поиск `q`, фильтр eventType, пагинация).
- `BulkDialog` — диалог массовых операций (ARCHIVE/RESTORE/SET_STATUS/ADD_TAG/REMOVE_TAG).

Сессия: access JWT только в памяти (`security/SessionManager`), refresh — AES/GCM
в Keystore (alias `visitpass_refresh`), шифротекст Base64 в SharedPreferences.
Сеть: Retrofit 32 метода (`net/VisitPassApi`), `AuthInterceptor` (Bearer + `X-Correlation-ID`),
`RefreshAuthenticator` (single-flight, 1 повтор), все вызовы — `enqueue`.

## Маппинг защиты (18 пунктов спеки §11 -> экраны)

| # | Пункт защиты | Где показывать |
|---|--------------|----------------|
| 1 | Backend (compose + health) | Терминал: `docker compose up --build --wait`, `curl /actuator/health -> UP` |
| 2 | Эмулятор + APK | `assembleDebug` -> install `app-debug.apk` на AVD `kr4-pixel` |
| 3 | Вход | `LoginActivity`: вход админом, неверный пароль -> «Неверный логин или пароль» |
| 4 | Рестарт-сессия | Убить и перезапустить приложение -> silent refresh -> сразу меню |
| 5 | Аналитика | `AnalyticsActivity`: 8 блоков, сходится с `curl /analytics/summary` |
| 6 | Список + поиск | `RequestListActivity`: фильтр (статус/риск/тег…), подпись про постраничный total при фильтре по риску |
| 7 | Страницы | Пагинация «страница X/Y, всего Z», size 20 |
| 8 | Создание/правка | `RequestFormActivity`: спиннер сотрудников, валидация, `version` на PUT; 409 -> «запись изменена» |
| 9 | Архив/восстановление | Карточка: архив -> бейдж, восстановление; permanent только ADMIN + архивная + подтверждение |
| 10 | Заметки | Блок заметок в карточке: список (автор/время/pin) + CRUD (OPERATOR+) |
| 11 | Bulk | Long-press в списке -> `BulkDialog` -> итог `ok=N fail=M` |
| 12 | CSV импорт | `CsvActivity`: SAF-пикер -> preview (validCount + ошибки) -> CREATE_ONLY/UPSERT |
| 13 | CSV экспорт | `CsvActivity`: экспорт по текущим фильтрам через SAF; пустой файл -> ошибка, apply недоступен |
| 14 | Справочник | `EmployeeListActivity`: CRUD + enable/disable (ADMIN) |
| 15 | Роли | Вход VIEWER: нет создания/правки, нет Users/Audit; OPERATOR: заявки + заметки, без админки |
| 16 | Пользователи | `UserListActivity` (ADMIN): создание -> временный пароль + копирование, правка, reset |
| 17 | Аудит | `AuditActivity` (ADMIN): поиск, фильтр eventType, все 7 полей события |
| 18 | Смена пароля + выход / код | `ChangePasswordActivity` -> wipe -> «войдите заново»; выход best-effort logout; код: `net/VisitPassApi.java` (Retrofit) + `security/` (Keystore) |

Рулинги (сервер шире клиента, озвучить на защите): permanent-гейт клиентский
(кнопка только у архивной); `risk`-фильтр режется в памяти (total постраничный);
`clientType:"NATIVE"` сервер игнорирует (200 живьём).

## Ручной чек-лист (Android Studio, без эмулятора в CI)

Устройство недоступно в автоматике — прогоняется вручную:

1. Поднять backend: `cd backend && docker compose --env-file ../.env up -d --build --wait`; `curl localhost:8080/actuator/health` -> `{"status":"UP"}`.
2. Открыть `android-client/` в Android Studio, дождаться sync Gradle (JDK 17).
3. Запустить AVD (API 35 arm64), `assembleDebug`, установить APK (`adb install -r app-debug.apk`).
4. Вход админом (`admin@example.com` + пароль из локального `.env`): открывается меню; неверный пароль -> ошибка на экране.
5. Закрыть и открыть приложение: сессия восстанавливается без логина (silent refresh).
6. Открыть аналитику: 8 блоков, числа сходятся с `curl /api/analytics/summary` с токеном.
7. Список заявок: фильтр по статусу, поиск `q`, сброс; пагинация листается.
8. Создать заявку (OPERATOR+), открыть карточку, отредактировать; второй PUT со старым `version` -> диалог 409.
9. Архивировать и восстановить заявку; permanent — только ADMIN у архивной с подтверждением.
10. Заметки в карточке: создать/закрепить/править/удалить.
11. Long-press в списке -> bulk SET_STATUS -> итог ok/fail.
12. CSV импорт: файл с ошибками -> preview с таблицей ошибок, apply недоступен; чистый файл -> CREATE_ONLY, затем UPSERT.
13. CSV экспорт: файл создаётся через SAF, 12 колонок, время `HH:mm`, теги через `;`.
14. Справочник: создать/править/disable/enable сотрудника (ADMIN).
15. Роли: войти VIEWER — нет кнопок создания, нет Users/Audit; OPERATOR — заявки есть, админки нет.
16. Пользователи (ADMIN): создать -> скопировать временный пароль; войти им -> принудительная смена пароля.
17. Аудит (ADMIN): поиск + фильтр eventType, все 7 полей видны.
18. Смена пароля -> «войдите заново»; выход -> экран логина, повторный вход требует пароль.

## Структура репозитория

- `backend/` — снапшот ESG3 (Docker + Spring Boot), заморожен.
- `android-client/` — Gradle-проект `VisitPassAndroid`
  (namespace `ru.mirea.visitpass.android`): `settings.gradle`,
  корневой `build.gradle`, `app/build.gradle`, `gradle.properties`,
  wrapper, манифесты, `network_security_config` (debug), ресурсы, 13 Activity.
- `docs/` — спека и план КР №4.
