# КР №4: Android-клиент системы заявок на посещение (вариант 151)

Дата: 2026-10-31. Статус: дизайн одобрен устно («делай»), спека ждёт ревью файла.

## 1. Контекст и цель

КР №4 — Android-клиент к backend КР №3 (ESG3, main `5007f87`).
Тема команды: заявки на посещение офиса, вариант 151.
Клиент работает только через REST API, прямого доступа к PostgreSQL нет.
Архив StudentHub локально отсутствует; строим чистую реализацию по тексту ТЗ,
как в КР №3. Язык — Java, Kotlin запрещён.

Результат: репозиторий ESG4 (backend-снапшот + `android-client/`),
debug APK собирается и работает в эмуляторе против backend из Docker,
закрыты все 11 функциональных разделов ТЗ и 18 пунктов показа на защите.

## 2. Состав ESG4

- `backend/` — разовый снапшот ESG3 main (SHA фиксируется в README),
  дальше заморожен: ни одного изменения, клиент адаптируется.
  `.env` не копируется (секреты), только `.env.example`.
- `android-client/` — Gradle-проект из ТЗ: `settings.gradle`,
  корневой `build.gradle`, `app/build.gradle`, `gradle.properties`,
  `gradle/wrapper` 8.13, манифесты, `network_security_config`.
- `docs/` — спека и план. `README.md` — запуск backend + сборка APK.

Именование: rootProject `VisitPassAndroid`,
namespace/applicationId `ru.mirea.visitpass.android`,
пакет `ru.mirea.visitpass.android`.
Gradle-свойства переименованы под тему:
`VISITPASS_DEBUG_API_URL`, `VISITPASS_API_URL`.

## 3. Стек (дословно из ТЗ)

AGP 8.13.2, Gradle Wrapper 8.13, compileSdk 37, targetSdk 35,
minSdk 26, Java 17. AppCompat 1.7.0, Activity 1.10.1,
CoordinatorLayout 1.2.0, RecyclerView 1.4.0, SwipeRefreshLayout 1.1.0,
Material 1.12.0, Retrofit 2.11.0, Gson Converter 2.11.0,
OkHttp 4.12.0, Gson 2.11.0, desugar_jdk_libs 2.1.5,
JUnit 4.13.2, androidx.test.ext:junit 1.2.1, espresso-core 3.6.1.
Новые зависимости запрещены. Если compileSdk 37 отсутствует в SDK —
взять последний доступный и зафиксировать отклонение в отчёте.

## 4. Структура клиента

Пакеты строго по ТЗ: `model` (DTO 1:1 к JSON), `net`
(Retrofit-интерфейс, OkHttp, interceptor, authenticator, ошибки),
`security` (сессия, шифрование refresh), `ui` (Activity),
`ui/adapter` (RecyclerView), `util` (чистая Java: валидация,
форматирование, файлы — без Android-зависимостей, чтобы unit-тесты
шли на JVM). Ресурсы: `res/layout` (по файлу на экран/диалог/строку),
`res/menu`, `res/values` (строки по файлам на зону:
`strings_login.xml`, `strings_requests.xml`… — общий `strings.xml`
не дробить между исполнителями; `colors.xml`, `themes.xml` — только
скелет). Русские строки интерфейса.

## 5. REST-контракт (привязка к ESG3, извлечён дословно из кода)

База: `http://10.0.2.2:8080/api/` (эмулятор),
`http://localhost:8080/api/` (стенд curl).
Авторизация: `Authorization: Bearer <accessToken>`.
Все пути `/api/...`, `{id}` — всегда UUID строкой.

### 5.1 Форматы

- Даты/время — строками: `LocalDate yyyy-MM-dd`,
  `LocalTime HH:mm:ss[.frac]` (сервер принимает и `HH:mm`),
  `LocalDateTime` ISO, `Instant` ISO UTC. UUID — строкой.
- Enum наружу UPPER, на вход case-insensitive.
- DTO клиента держат даты/enum/UUID строками, парсинг — в `util`,
  чтобы модель оставалась тупой и терпимой к дрейфу.
- Ошибки — единый конверт `ApiError`:
  `{timestamp, status, error, message, path, correlationId}`.
  Маппинг: 400 данные, 401 авторизация, 403 права,
  404 запись, 409 версия, 423 блокировка, 500 прочее.
- Страницы Spring: клиент читает
  `{content[], totalElements, totalPages, number, size}`,
  остальное игнорирует (Gson лишнее отбрасывает).
- Список заявок: `sort=visitDate|createdAt|guestCount` +
  отдельный `dir=asc|desc`; `size` кап 100; `page` 0-based.
- Админка: стандартный `sort=prop,dir` (users: `email,name`;
  audit: `createdAt,eventType`).
- CSV экспорта — 12 колонок строго:
  `requestCode,visitorFullName,visitorDocumentType,hostEmployeeId,`
  `purpose,visitDate,timeFrom,timeTo,status,guestCount,needsEscort,tags`
  (время `HH:mm`, теги через `;`). Номера документа в CSV нет.

### 5.2 Эндпоинты (32)

Auth (`/api/auth`, login/refresh без токена):
`POST /login <- {email,password,clientType:"NATIVE"} ->
{accessToken,refreshToken,user,mustChangePassword}` (401 uniform,
423 при lockout 5 fails/15 мин);
`POST /refresh <- {refreshToken} -> {accessToken,refreshToken}`
(ротация; 401 протух/отозван; 403 при mustChange);
`POST /logout <- {refreshToken}` (Bearer, 200 пусто, идемпотентен);
`GET /me -> {id,email,name,roles,active,mustChangePassword}`;
`POST /change-password <- {oldPassword,newPassword}`
(new: 8+ символов, буква+цифра, иначе 400; неверный старый — 400;
200 пусто, все сессии отозваны).
Mcp-гард: токен с `mcp=true` пускает только `/me` и
`/change-password`, остальное — 403 `Password change required`.

Заявки (`/api/requests`; чтение VIEWER+, запись OPERATOR+):
`GET /` (фильтры `q,employeeId,status,escort,risk,tag,archived,
minGuests,maxGuests`, сортировка, пагинация; `risk` режется
в памяти — totalElements при нём постраничный);
`GET /{id}`; `POST /` (201; поля по §5.3; `passNumber` и
`requestCode` назначает сервер);
`PUT /{id}` (тело создания + обязательный `version`; чужой — 409;
`tags:null` — не трогать, иначе заменить);
`DELETE /{id}` (архив -> 200 карточка);
`POST /{id}/restore`;
`DELETE /{id}/permanent` (ADMIN; 200 `{"status":"deleted"}`;
403 при выключенном флаге — по умолчанию выключен).
Заметки: `GET /{id}/notes` (VIEWER+, массив),
`POST /{id}/notes <- {text,pinned?}` (201),
`PUT /notes/{noteId}` (текст обязателен, 400 на пустой),
`DELETE /notes/{noteId}` (204).
Bulk: `POST /bulk <- {ids[],operation,status?,tag?} -> 200 всегда
{succeeded[],failed[{id,error}]}` (операции ARCHIVE/RESTORE/
SET_STATUS/ADD_TAG/REMOVE_TAG).

Справочник (`/api/employees`; чтение — любой залогиненный,
запись — строго ADMIN): `GET /[?active]` (простой массив),
`GET /{id}`, `POST /`, `PUT /{id}`,
`POST /{id}/enable|disable`.
`EmployeeResponse{id,fullName,department,role,active}`.

Аналитика: `GET /api/analytics/summary` (любой залогиненный) ->
`{total,active,archived,escortCount,avgGuestCount,
byEmployee[{employeeId,employeeName,count}],byStatus{},byRisk{}}`
(разбивки — по активным).

CSV: `GET /requests/export` (VIEWER+, фильтры списка без
пагинации, `text/csv` + attachment);
`POST /requests/import/preview` (multipart `file`) ->
`{validCount,errors[{row,field,message}]}` (строки с 1-й данных,
записи нет);
`POST /requests/import/apply?mode=CREATE_ONLY|UPSERT`
(multipart `file`) -> `{created,updated,errors}`.

Админка (`/api/admin`, строго ADMIN):
`GET /users` (Page `UserResponse{id,email,name,roles,active,
mustChangePassword}`);
`POST /users <- {email,name,roles[]} -> 201 + temporaryPassword`
(12 букв+цифр, mustChange выставлен);
`PUT /users/{id}` (все поля опциональны);
`POST /users/{id}/reset-password -> {temporaryPassword}`;
`GET /audit?q&eventType` (Page
`{createdAt,eventType,entityType,entityUuid,description,
correlationId,username}`).

### 5.3 Поля заявки

`RequestResponse{id,requestCode,version,
visitor{fullName,documentType,documentNumber},
host{id,fullName,department},purpose,visitDate,timeFrom,timeTo,
status,passNumber?,arrivedAt?,leftAt?,guestCount,needsEscort,
risk,archived,tags[],createdAt,updatedAt}`.
Создание: `visitorFullName` 2..150, `visitorDocumentType`
(PASSPORT/DRIVER_LICENSE/MILITARY_ID/OTHER),
`visitorDocumentNumber` ≤30, `hostEmployeeId` UUID активного
сотрудника, `purpose` 5..1000, `visitDate` ≤ сегодня+6 мес,
`timeFrom<timeTo` внутри 08:00–20:00 длительностью 15 мин–12 ч,
`status?` (дефолт SUBMITTED), `guestCount?` 1..50,
`needsEscort?`, `tags?`. Клиент проверяет то же до отправки.

### 5.4 Рулинги (бэкенд заморожен)

- `clientType:"NATIVE"` в теле логина: сервер лишнее поле
  игнорирует (доказано живьём: 200), требование ТЗ выполнено
  без изменений сервера.
- Permanent: серверного archived-гейта нет — гейт клиентский
  (кнопка только у архивной + ADMIN + подтверждение).
  На защите озвучить, что сервер шире.
- `risk`-фильтр: totalElements постраничный — в UI подпись
  «при фильтре по риску всего показано на странице».

## 6. Auth и сессии

- Login: форма -> `POST /login` с `clientType:"NATIVE"`.
  `mustChangePassword=true` -> экран смены пароля до меню.
  401 -> «Неверный логин или пароль», 423 -> текст блокировки.
- Access JWT — только в памяти процесса (`SessionManager`,
  listeners на смену). Refresh — AES/GCM ключом из Keystore
  (alias `visitpass_refresh`), шифротекст Base64 в
  SharedPreferences; IV префиксом. Пароль не сохраняется нигде.
- Старт: refresh есть -> silent refresh с прогрессом -> `me` ->
  меню; нет/провал -> wipe -> логин.
- Logout: `POST /logout` best-effort -> wipe памяти и prefs ->
  логин. Refresh-ошибка в любом месте -> wipe -> логин.
- Смена пароля: успех -> wipe -> логин с «войдите заново»
  (сервер отозвал все сессии).
- Потеря ключа Keystore (переустановка) -> wipe -> логин.

## 7. Сеть

`VisitPassApi` — Retrofit-интерфейс, 32 метода по §5.2,
имена и DTO по предметной области (Student-термины запрещены).
`AuthInterceptor`: Bearer (кроме login/refresh) +
`X-Correlation-ID` (UUID на каждый запрос).
`RefreshAuthenticator`: synchronized single-flight
(чужой поток уже обновил — переиспользовать новый токен),
один повтор исходного запроса, провал — wipe и логин.
Все вызовы — `enqueue`, сеть вне UI-потока.
Ошибки парсятся в `ApiError`, показываются `message`.
HttpLoggingInterceptor запрещён; лог — только метод+путь+код.
Grep по `Log.` на токены/пароли — в интеграции.

## 8. Экраны

- Login (логин/пароль/вход/ошибка), ChangePassword
  (старый/новый/повтор + политика), MainMenu
  (пользователь, роли-гейты пунктов, аналитика, заявки,
  справочник, пользователи+аудит только ADMIN, смена пароля, выход).
- Analytics: 8 блоков из `/summary` (total/active/archived,
  escortCount, avgGuestCount, таблицы byEmployee/byStatus/byRisk).
- RequestList: RecyclerView + SwipeRefresh + серверная пагинация
  (страница X/Y, всего Z, size 20) + умный фильтр (все 10
  параметров §5.2 + сортировка + сброс) + мультивыбор
  (long-press, панель bulk) + создание (OPERATOR+) + CSV-кнопки.
- RequestCard: поля, статус, host, гости, escort, теги, риск,
  архив-бейдж, pass/arrived/left; правка (OPERATOR+),
  архив/восстановление, permanent (ADMIN + архивная +
  подтверждение), блок заметок (список + CRUD + автор/время/pin).
- RequestForm: создание/правка; справочник с backend
  (спиннер, без ручного UUID); статус-спиннер; гости; escort;
  теги строкой через запятую; валидация §5.3 на клиенте;
  на PUT — актуальный `version`; 409 -> «запись изменена,
  обновите карточку».
- Employees: список + CRUD + enable/disable (ADMIN),
  обновление после изменения.
- Bulk-диалог: 5 операций, условные поля статуса/тега,
  итог `ok=N fail=M` + детали ошибок по записям.
- Csv: SAF-пикер -> preview (validCount + таблица ошибок) ->
  при 0 ошибок кнопки CREATE_ONLY/UPSERT -> итог
  created/updated/errors; экспорт по текущим фильтрам
  через SAF-создание файла.
- Users (ADMIN): список + создание (показ временного пароля
  с копированием) + правка ролей/активности + reset.
- Audit (ADMIN): список + поиск `q` + фильтр eventType +
  сортировка + пагинация, все 7 полей события.

## 9. Сборка

Debug: `API_BASE_URL http://10.0.2.2:8080/api/`
(перекрывается `-PVISITPASS_DEBUG_API_URL`), applicationIdSuffix
`.debug`, cleartext + `network_security_config`
(10.0.2.2/localhost/127.0.0.1).
Release: `https://example.invalid/api/` (прод-бэкенда нет,
защита на debug), minify+shrink+proguard, cleartext запрещён.
Манифест: INTERNET, `allowBackup=false`,
`usesCleartextTraffic=false` (debug перекрывает).
APK: `android-client/gradlew assembleDebug` ->
`app/build/outputs/apk/debug/`.

## 10. Тесты

Три JVM unit-теста (минимум ТЗ): политика паролей
(границы 8+/буква/цифра), валидатор заявки
(обязательные/диапазоны/окно времени), маппинг
статусов/рисков в русские UI-строки.
Фикстуры — выдуманные, реальных паролей/JWT нет.
Команда: `:app:testDebugUnitTest`.
Живой прогон: эмулятор против Docker-backend по чек-листу
защиты (§12): вход, рестарт-сессия, все экраны, роли,
CSV оба направления, смена пароля, выход.

## 11. Защита

Маппинг 18 пунктов показа на разделы: backend (compose+health),
эмулятор+APK, вход (§8 Login), рестарт-сессия (§6),
аналитика, список+поиск, страницы, создание/правка,
архив/восстановление, заметки, bulk, CSV импорт/экспорт,
справочник, роли, пользователи, аудит, смена пароля+выход,
код Retrofit + хранилище токенов (§7, §6).

## 12. Вне скоупа

Изменения backend, Kotlin/корутины/новые зависимости,
прод-HTTPS-бэкенд, офлайн-кэш, StudentHub-термины,
реконструкция архива-примера.
