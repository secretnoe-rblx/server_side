# ServerSide

Серверный мод для Minecraft: авторизация игроков через Discord-бота.

Новый игрок при входе попадает в отдельное измерение `auth_world` в режиме приключения и получает
одноразовый ключ. Пока ключ не подтверждён в Discord — играть нельзя. После команды `/mc_auth <ключ>`
бот переносит игрока в обычный мир и выдаёт режим выживания.

**Стек:** Minecraft 1.21.1 · NeoForge 21.1.x · Kotlin (через KotlinForForge) · JDA (Discord)

---

## Требования

| | |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x |
| Java | **21** (NeoForge 1.21.1 не работает на других) |
| KotlinForForge | **5.x** — обязателен, мод написан на Kotlin |
| Discord | приложение с ботом (нужен токен) |

---

## Установка на сервер

### 1. Положить моды

В папку `mods/` сервера:

- `serverside-1.0-SNAPSHOT.jar` — этот мод
- `kotlinforforge-neoforge-5.x.x.jar` — [KotlinForForge](https://modrinth.com/mod/kotlin-for-forge) (версия **для NeoForge**)

> Без KotlinForForge мод не загрузится: он отдаёт Kotlin-рантайм и загрузчик Kotlin-модов.

### 2. Создать Discord-бота

1. [Discord Developer Portal](https://discord.com/developers/applications) → **New Application**.
2. Вкладка **Bot** → **Reset Token** → скопировать токен.
3. Вкладка **OAuth2 → URL Generator**: отметить scopes `bot` и `applications.commands`,
   открыть полученную ссылку и пригласить бота на свой сервер Discord.

Привилегированные интенты не нужны — бот работает только через слэш-команды.

### 3. Прописать токен

Запустить сервер **один раз**, чтобы мод создал конфиг. Затем остановить и открыть:

```
<папка мира>/serverconfig/serverside-server.toml
```

> Это не `config/`. Конфиги типа SERVER в NeoForge лежат внутри мира.

```toml
[discord_bot]
    token = "ВАШ_ТОКЕН_БОТА"
```

Запустить сервер снова. В логах должно появиться:

```
discord_bot_manager launched
```

Слэш-команда `/mc_auth` регистрируется автоматически при старте.

---

## Как это работает для игрока

1. Игрок заходит на сервер → его переносит в `auth_world`, режим **приключение**.
2. В чате приходит ключ (кликабельный — копируется в буфер).
3. В Discord игрок пишет боту: `/mc_auth <ключ>`.
4. Бот переносит игрока в обычный мир и выдаёт **выживание**.

Ключ живёт **5 минут**. Если не успел — достаточно перезайти на сервер за новым.

---

## Сборка из исходников

Нужен **JDK 21**. Если системный `JAVA_HOME` указывает на другую версию, задайте его для сборки:

```bash
# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew build

# Linux / macOS
export JAVA_HOME=/path/to/jdk-21
./gradlew build
```

Готовый jar: `build/libs/serverside-1.0-SNAPSHOT.jar`

Запуск тестового сервера из исходников:

```bash
./gradlew runServer
```

### Про Kotlin

Мод написан на Kotlin и грузится через `modLoader = "kotlinforforge"`, поэтому `@Mod` объявлен на `object`.

Версия Kotlin-плагина в `build.gradle` должна **совпадать с версией `kotlin-stdlib`, которую приносит
KotlinForForge**. Иначе сборка падает с `incompatible metadata version`. Обновляете KFF — проверьте Kotlin.

---

## Известные ограничения

- `Database` — пустая заглушка, SQLite ещё не реализован.
- Координаты точки выхода в обычный мир зашиты в код (`72, 64, 144`).
- Название сервера в приветственных сообщениях — заглушка `___`.
- Ключ не привязан к Discord-аккаунту: авторизоваться может любой, кто получил ключ.

---

## Лицензия

MIT
