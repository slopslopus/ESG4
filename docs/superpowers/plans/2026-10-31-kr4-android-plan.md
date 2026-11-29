# KR4 Android Client Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Android Java-клиент (вариант 151) в ESG4, все 11 разделов ТЗ, debug APK работает в эмуляторе против backend КР №3.

**Architecture:** Тонкий клиент: DTO 1:1 к JSON ESG3, Retrofit + OkHttp (interceptor/authenticator), доступ в памяти + refresh в Keystore/GCM, Activity-экраны, чистая-Java `util` для JVM-тестов.

**Tech Stack:** Java 17, AGP 8.13.2, compileSdk 37 / target 35 / min 26, Retrofit 2.11.0 + Gson, OkHttp 4.12.0, Material 1.12.0, JUnit 4.13.2.

**Spec:** `docs/superpowers/specs/2026-10-31-kr4-android-design.md` — авторитет при конфликтах.

## Global Constraints

- Backend из ESG3 main `5007f87` копируется разово и замораживается: ноль изменений после Task 1. Копия командой `git -C /Users/d.d.lyapunov/GolandProjects/ESG3 archive main backend .env.example | tar -x -C /Users/d.d.lyapunov/GolandProjects/ESG4` (`.env` не копировать: его нет в git, в архив не попадёт). Backend поднимается из `ESG4/backend/` командой `docker compose --env-file ../.env up -d --build --wait`.
- Стек и версии — из спеки §3 дословно; новые зависимости запрещены; Kotlin запрещён. Если compileSdk 37 отсутствует в SDK — 36 (максимальный доступный, фиксируется в отчёте, на коде не сказывается).
- Пакеты строго: `model`, `net`, `security`, `ui`, `ui/adapter`, `util` (чистая Java, без `android.*`). Русские строки UI в `res/values/strings_<зона>.xml` (по файлу на задачу); общий `strings.xml` запрещён. Student-термины запрещены везде; namespace `ru.mirea.visitpass.android`. Сеть только `enqueue`, UI-обновления на главном потоке.
- Пароли/токены: нигде не сохраняются открытым текстом, не выводятся в Logcat (проверка grep в Task 8).
- Emulator + adb: SDK в `$HOME/Library/Android/sdk` (Homebrew cmdline-tools). AVD `kr4-pixel` (API 35 arm64, создан вручную): запуск `$HOME/Library/Android/sdk/emulator/emulator -avd kr4-pixel -no-window -no-audio -no-snapshot -memory 4096`, ожидание `adb wait-for-device` + `sys.boot_completed=1`. `avdmanager` образы НЕ видит — не использовать.
- Точка входа приложения (launcher Activity) выбирается в Task 4 и фиксируется в отчёте; все задачи ссылаются на неё.
- Каждый коммит: `assembleDebug` + `:app:testDebugUnitTest` зелёные.

- Пустой/медленный backend: список показывает пустое состояние и ошибку сети текстом, а не вечный спиннер.
- 401 посреди сессии: silent refresh чинит прозрачно; провал refresh ведёт на логин с чистой сессией.
- 409 на PUT: диалог «запись изменена» с кнопкой обновления карточки.
- Поворот экрана во время запроса: никаких крашей от потерянного Activity.
- CSV-файл в 0 байт и файл без шапки: превью показывает ошибку, apply недоступен.

---

### Task 1: Репозиторий + backend-снапшот + Gradle-скелет

**Files:**
- Copy: ESG3 `backend/`, `.env.example` -> ESG4 (команда в Global Constraints; `.env`, `target/`, `.superpowers/` в архив не попадают).
- Create: `README.md`, `android-client/settings.gradle`, `android-client/build.gradle`, `android-client/gradle.properties`, `android-client/app/build.gradle`, `android-client/settings` wrapper (gradle/wrapper/*, gradlew), `android-client/app/src/main/AndroidManifest.xml`, `android-client/app/src/debug/AndroidManifest.xml`, `android-client/app/src/debug/res/xml/network_security_config.xml`, `android-client/app/src/main/res/values/{colors.xml,themes.xml}`, `android-client/app/proguard-rules.pro`, заглушка `MainActivity.java + activity_main.xml` («VisitPass», для проверки сборки).

**Interfaces:**
- Consumes: спека §2, §3, §9.
- Produces: собираемый скелет; `VISITPASS_DEBUG_API_URL` (дефолт `http://10.0.2.2:8080/api/`), `VISITPASS_API_URL` (дефолт `https://example.invalid/api/`).

- [ ] **Step 1: Копия backend.** Команда из Global Constraints. Записать SHA `5007f87` в README.
- [ ] **Step 2: Gradle-скелет.** Файлы из ТЗ дословно, переименовать `STUDENTHUB_*` -> `VISITPASS_*`, namespace `ru.mirea.visitpass.android`, rootProject `VisitPassAndroid`.
- [ ] **Step 3: Сборка.** `cd android-client && ./gradlew assembleDebug` -> BUILD SUCCESSFUL, APK в `app/build/outputs/apk/debug/`.
- [ ] **Step 4: Backend из ESG4.** `cd backend && docker compose --env-file ../.env up -d --build --wait` -> `curl /actuator/health` UP. `../.env` — скопировать из `.env.example` и заполнить (секреты по README ESG3); в коммит НЕ включать. Оставить поднятым.
- [ ] **Step 5: Коммит.** `git add -A` (кроме `.env`!) `git commit -m "chore: ESG4 snapshot + android skeleton"`.

### Task 2: DTO + Retrofit-интерфейс + ошибки

**Files:**
- Create: `model/` (~20 классов: `Page.java`, auth: `LoginRequest{email,password,clientType}`, `LoginResponse`, `TokenResponse`, `RefreshRequest`, `UserDto`, `ChangePasswordRequest`; `RequestResponse{VisitorPart,HostPart}`, `CreateRequestDto`, `UpdateRequestDto{version}`; `NoteResponse`, `NoteDto`; `BulkRequest`, `BulkResponse{FailedItem}`; `EmployeeResponse`, `EmployeeDto`; `AnalyticsResponse{EmployeeStat}`; `UserResponse`, `CreateUserDto`, `CreateUserResponse`, `UpdateUserDto`, `ResetPasswordResponse`; `AuditEventDto`; csv: `ImportPreview`, `ImportApply`, `CsvRowError`), `net/VisitPassApi.java` (32 метода), `net/ApiError.java`, `net/ErrorParser.java`.
- Test: `CsvControllerTest`-аналог не нужен; контракт проверяется интеграцией (Task 9).

**Interfaces:**
- Consumes: спека §5 (точные имена полей/путей/статусов).
- Produces: `VisitPassApi` + DTO для всех задач; `ErrorParser.parse(Response<?>) -> ApiError`.

- [ ] **Step 1: DTO.** Все поля — имена JSON ESG3 1:1; даты/enum/UUID — `String`; Page читает `content,totalElements,totalPages,number,size`.
- [ ] **Step 2: Интерфейс.** 32 метода, пути спеки §5.2; `@Query`/`@Path`/`@Body`/`@Multipart`; export — `@Streaming ResponseBody`; bulk/import — точные тела.
- [ ] **Step 3: Проверка.** `./gradlew :app:assembleDebug` -> SUCCESS.
- [ ] **Step 4: Коммит.** `git commit -m "feat: android DTOs and Retrofit API"`.

### Task 3: Сессия + шифрование + сеть

**Files:**
- Create: `security/SessionManager.java` (access в памяти + listeners), `security/TokenStorage.java` (Keystore alias `visitpass_refresh`, AES/GCM/NoPadding, IV‖cipher Base64 в prefs `visitpass_tokens`), `security/PasswordPolicy.java` (8+/буква/цифра — зеркало сервера), `net/AuthInterceptor.java` (Bearer кроме login/refresh + `X-Correlation-ID` UUID), `net/RefreshAuthenticator.java` (synchronized single-flight, 1 повтор), `net/ApiClient.java` (синглтон сборки Retrofit/OkHttp).
- Test: `test/.../PasswordPolicyTest.java` (границы: 7/8 символов, без цифр, без букв, валидный).

**Interfaces:**
- Consumes: Task 2 (`VisitPassApi`, DTO auth), спека §6, §7.
- Produces: `ApiClient.get() -> VisitPassApi`, `SessionManager` (login/logout/wipe/listeners), `TokenStorage` (save/load/clear).

- [ ] **Step 1: Тест политики.** Красный -> зелёный (`:app:testDebugUnitTest --tests PasswordPolicyTest`). Плюс ручная проверка TokenStorage в эмуляторе: save->load round-trip и clear (шаг 3).
- [ ] **Step 2: Реализация.** Single-flight: второй поток ждёт монитор и переиспользует свежий токен; провал -> wipe+listeners.
- [ ] **Step 3: Проверка.** `assembleDebug` + `testDebugUnitTest` -> PASS. Keystore round-trip проверен в эмуляторе (install APK Task 1 + `adb shell` smoke через временную debug-кнопку ИЛИ отложен до Task 4 login — зафиксировать выбор в отчёте).
- [ ] **Step 4: Коммит.** `git commit -m "feat: android session, keystore, network"`.

### Task 4: Вход + меню + аналитика + смена пароля

**Files:**
- Create: `ui/{LoginActivity,ChangePasswordActivity,MainMenuActivity,AnalyticsActivity}.java`, `util/Ui.java` (тосты/ошибки на главном потоке, показ `ApiError.message`), layout 4 шт + `strings_login.xml`, `strings_menu.xml`, `strings_analytics.xml`.
- Test: ручной прогон в эмуляторе (шаг 4).

**Interfaces:**
- Consumes: Task 3 (сессия, сеть), спека §8 (Login/ChangePassword/MainMenu/Analytics).
- Produces: точки входа `MainMenuActivity`, готовые экраны для навигации.

- [ ] **Step 1: Login.** Поля/кнопка/ошибка; `clientType:"NATIVE"` в теле; `mustChangePassword` -> смена пароля; silent-refresh при старте.
- [ ] **Step 2: Меню + гейты.** Пункты по ролям (users/audit только ADMIN — скрыты остальным); инфо пользователя; выход.
- [ ] **Step 3: Аналитика.** 8 блоков из `/summary`, таблицы разбивок.
- [ ] **Step 4: Эмулятор.** APK ставится, вход test-ролями, аналитика сходится с curl, рестарт приложения восстанавливает сессию.
- [ ] **Step 5: Коммит.** `git commit -m "feat: android login menu analytics password"`.

### Task 5: Список + карточка + форма заявок

**Files:**
- Create: `ui/{RequestListActivity,RequestCardActivity,RequestFormActivity}.java`, `ui/adapter/RequestAdapter.java`, `util/{RequestValidator.java,UiFormat.java}`, layout 4 шт + строки `strings_requests.xml`.
- Test: `test/.../{RequestValidatorTest,UiFormatTest}.java` (диапазоны/окно времени/теги; маппинг SUBMITTED->«Подана»…, LOW/MEDIUM/HIGH->русские).

**Interfaces:**
- Consumes: Tasks 2–4, спека §5.3, §8 (RequestList/Card/Form).
- Produces: CRUD заявок в UI; `RequestValidator`/`UiFormat` для Task 7.

- [ ] **Step 1: Тесты.** Красные: валидатор (пустые обязательные, гости 0/51, окно 07:00, теги ` A,,B `->`[a,b]`), форматтер (все статусы+риски). FAIL ожидаем.
- [ ] **Step 2: Список.** RecyclerView + SwipeRefresh + пагинация (страница/всего, size 20) + фильтр (10 параметров + сортировка + сброс) + переход в карточку.
- [ ] **Step 3: Карточка.** Все поля §8, архив/восстановление, 409-диалог с обновлением.
- [ ] **Step 4: Форма.** Спиннер сотрудников с backend, спиннер статуса, валидация до отправки, `version` на PUT.
- [ ] **Step 5: Прогон + коммит.** Тесты PASS, `git commit -m "feat: android requests list card form"`.

### Task 6: Справочник + заметки + bulk + permanent

**Files:**
- Create: `ui/{EmployeeListActivity,EmployeeFormActivity,BulkDialog}.java`, адаптер сотрудников, заметки — блок в `RequestCardActivity` (modify) + `ui/adapter/NoteAdapter.java`, layout 4 шт + `strings_employees.xml`, `strings_notes.xml`, `strings_bulk.xml`.

**Interfaces:**
- Consumes: Tasks 2, 5 (DTO, `UiFormat`), спека §8 (Employees/Notes/Bulk/permanent).
- Produces: полный цикл справочника, заметок, bulk.

- [ ] **Step 1: Сотрудники.** Список + CRUD + enable/disable (ADMIN), обновление экрана.
- [ ] **Step 2: Заметки.** Список в карточке (автор/время/pin) + создание/правка/удаление (OPERATOR+).
- [ ] **Step 3: Bulk + permanent.** Multiselect в списке (long-press) + диалог 5 операций + итог ok/fail; permanent — ADMIN + архивная + подтверждение.
- [ ] **Step 4: Прогон + коммит.** `git commit -m "feat: android employees notes bulk"`.

### Task 7: CSV + пользователи + аудит

**Files:**
- Create: `ui/{CsvActivity,UserListActivity,UserFormActivity,AuditActivity}.java`, `util/CsvFiles.java` (SAF чтение/запись через `ContentResolver`), адаптеры, layout 5 шт + `strings_csv.xml`, `strings_admin.xml`.

**Interfaces:**
- Consumes: Tasks 2–3, 5 (`UiFormat`), спека §8 (Csv/Users/Audit).
- Produces: все экраны ТЗ.

- [ ] **Step 1: CSV.** SAF-пикер -> preview (validCount + таблица ошибок) -> CREATE_ONLY/UPSERT при 0 ошибок -> итог; экспорт через SAF; пустой файл -> ошибка, apply недоступен (Review Focus 5).
- [ ] **Step 2: Users.** Список + создание (показ+копирование временного пароля) + правка + reset/disability (ADMIN).
- [ ] **Step 3: Audit.** Поиск `q` + eventType + сортировка + пагинация, все 7 полей.
- [ ] **Step 4: Прогон + коммит.** `git commit -m "feat: android csv users audit"`.

### Task 8: Прочность + Logcat-аудит + поворот

**Files:**
- Modify: экраны по находкам (прогресс/ошибки/пустые состояния, `android:configChanges` или retained-задачи — выбрать минимальное).
- Test: ручной прогон Review Focus 1–4.

**Interfaces:**
- Consumes: Tasks 4–7.
- Produces: приложение без спиннеров-зависаний, крашей поворота, утечек токенов в лог.

- [ ] **Step 1: Grep-аудит.** `grep -rn "Log\." app/src/main` — каждый вызов без токенов/паролей; HttpLoggingInterceptor отсутствует.
- [ ] **Step 2: Состояния.** Пустые списки, ошибки сети текстом, 401->refresh->логин, 409-диалог везде где PUT.
- [ ] **Step 3: Поворот.** Эмулятор: поворот на списке/карточке/форме во время запроса — без крашей.
- [ ] **Step 4: Коммит.** `git commit -m "fix: android robustness pass"`.

### Task 9: Сквозная проверка в эмуляторе + README

**Files:**
- Modify: `README.md` (запуск backend, сборка, адреса, учётки, маппинг защиты).
- Test: чек-лист 18 пунктов спеки §11 живьём.

**Interfaces:**
- Consumes: Tasks 1–8.
- Produces: доказанная защита; правки — коммитами `fix:` по находкам.

- [ ] **Step 1: Чистый стенд.** `down -v` + `up --build` из ESG4; backend здоров.
- [ ] **Step 2: Чек-лист.** Все 18 пунктов §11: вход, рестарт-сессия, экраны, роли, CSV оба направления, смена пароля, выход. FAIL -> фикс-коммит.
- [ ] **Step 3: README.** Адреса (эмулятор/физика через adb reverse), учётки из `.env.example`, команды.
- [ ] **Step 4: Коммит.** `git commit -m "docs: KR4 defense checklist passed"`.

### Task 10: Validation-swarm

**Files:** правки по находкам; отчёт — в файл плана-отчётов, не в репозиторий.
**Interfaces:**
- Consumes: Tasks 1–9.
- Produces: 3 вердикта (Validator/EdgeCases/E2E) + закрытый фикс-лист.

- [ ] **Step 1: Рой.** 3 read-only ревьюера параллельно (спека vs код, границы, сквозные сценарии).
- [ ] **Step 2: Триаж.** Реальные баги — коммиты `fix:`, придирки — deferred с причиной.
- [ ] **Step 3: Финал.** Сьют зелёный, стенд поднят.
