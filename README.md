# КР №4: Android-клиент системы заявок на посещение (вариант 151)

Backend — разовый снапшот ESG3 main `5007f87` (каталог `backend/`), заморожен:
ни одного изменения, клиент адаптируется. `.env` в репозиторий не входит
(только `.env.example`).

## Запуск backend

```bash
cp .env.example .env   # только если .env нет; заполнить секреты
cd backend && docker compose --env-file ../.env up -d --build --wait
curl http://localhost:8080/api/actuator/health   # {"status":"UP"}
```

## Сборка APK

Требуются JDK 21+ и Android SDK (`ANDROID_HOME=$HOME/Library/Android/sdk`).
compileSdk — 36 (API 37 отсутствует в публичном SDK, рулинг плана Task 1).

```bash
cd android-client && ./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Структура репозитория

- `backend/` — снапшот ESG3 (Docker + Spring Boot), заморожен.
- `android-client/` — Gradle-проект `VisitPassAndroid`
  (namespace `ru.mirea.visitpass.android`): `settings.gradle`,
  корневой `build.gradle`, `app/build.gradle`, `gradle.properties`,
  wrapper, манифесты, `network_security_config` (debug), ресурсы, stub `MainActivity`.
- `docs/` — спека и план КР №4.
