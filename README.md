# SwordLink

Плагин-набор для связывания Velocity-прокси и Spigot/Paper-серверов по TCP-сокету.
Сохраняет инвентарь, класс и монеты игрока на прокси и переносит их между
игровыми серверами при переходе игрока.

## Возможности

- **Перенос инвентаря между серверами** — при переключении игрока с одного
  игрового сервера на другой инвентарь сохраняется на прокси и выдаётся на
  новом сервере (события `PreItemsGiveEvent` / `ItemsGaveEvent` позволяют
  другим плагинам вмешаться в выдачу).
- **Классы игроков** — `voin`, `merchant`, `miner` хранятся в базе прокси,
  синхронизируются через LuckPerms (`class.*`) и дают соответствующие
  эффекты/максимальное здоровье.
- **Монеты** — на прокси доступны команды `GetCoins` / `DepositCoins`
  для других плагинов.
- **Многоразовые зелья** — настраиваемые через `config.yml` зелья с
  ограниченным количеством использований (PDC-счётчик), выдаются командой
  `/repot`.
- **SQLite на прокси** — таблица `players` (`name`, `inventory`, `coins`,
  `class`) в файле `database.db`.

## Модули

| Модуль     | Артефакт                        | Назначение                                        |
|------------|---------------------------------|---------------------------------------------------|
| `util`     | библиотека                      | TCP-мессенджер, VarInt, YAML-конфигурация         |
| `spigot`   | `SwordLink-Spigot-<ver>.jar`    | серверная часть, ставится в `plugins/`            |
| `velocity` | `SwordLink-Velocity-<ver>.jar`  | прокси-часть, ставится в `plugins/` Velocity      |

Связь: прокси слушает свой порт и опрашивает каждый игровой сервер на его
порту; обмен идёт по TCP с паролем в начале каждого сообщения.

## Требования

- **JDK 17–21** (Gradle 8.7 не запускается на JDK 25+; исходники
  компилируются с `--release 17`)
- Spigot/Paper **1.20.1** и Velocity **3.4.0**
- LuckPerms (для синхронизации классов)

## Сборка

```bash
./gradlew build
```

Если `gradlew` не исполняемый: `chmod +x gradlew`.

Готовые jar:

```
spigot/build/libs/SwordLink-Spigot-0.1.0.jar
velocity/build/libs/SwordLink-Velocity-0.1.0.jar
```

`gradlew build` собирает и shadow-jar (в том числе `util` и сторонние
зависимости внутрь артефакта).

## Установка

1. Скопируйте `SwordLink-Velocity-<ver>.jar` в `plugins/` Velocity,
   `SwordLink-Spigot-<ver>.jar` в `plugins/` каждого игрового сервера.
2. Запустите серверы один раз, чтобы создались конфиги, затем отредактируйте их.

### `plugins/SwordLink/config.yml` (Velocity)

```yaml
password: "..."        # общий пароль, должен совпадать на всех серверах
port: 10000            # порт, который слушает прокси

ports:                 # имя сервера в velocity.toml -> его игровой порт
  roleplay-1: 10001
  rpg-1: 10002
  resources-1: 10003
```

### `plugins/SwordLink/config.yml` (Spigot)

```yaml
password: "..."        # тот же пароль, что у прокси
velocity_port: 10000   # порт прокси (должен совпадать с port у прокси)
port: 10001            # уникальный порт этого игрового сервера

reusable_potions:      # описание многоразовых зелей для /repot
  strength:
    potion_type: strength
    potion_duration: 600
    potion_amplifier: 0
    name: "&cМногоразовое зелье силы"
    lore:
      - "&7Можно использовать 5 раз!"
```

Правила:

- `password` одинаков на прокси и всех игровых серверах;
- `port` каждого игрового сервера уникален и совпадает со значением в
  `ports` на прокси;
- ключи `ports` — точные имена серверов из `velocity.toml`.

> ⚠️ В репозитории лежат конфиги с паролем по умолчанию. Перед публикацией
> и на боевых серверах задайте свой пароль.

## Команды и права

| Команда / право                        | Описание                                   |
|----------------------------------------|--------------------------------------------|
| `/repot <игрок> <зелье>`               | выдать многоразовое зелье (нужен консоль)  |
| `swordlink.command.repot`              | право на команду                            |
| `class.voin`, `class.merchant`, `class.miner` | права LuckPerms, определяющие класс   |

## События (API для других плагинов)

- `PreItemsGiveEvent(Player, ItemStack[])` — вызывается перед выдачей
  инвентаря, можно изменить содержимое;
- `ItemsGaveEvent(Player)` — вызывается после выдачи.

## Деплой на локальный SwordLand

`send.sh` копирует свежесобранный spigot-jar в `plugins/` всех локальных
серверов и velocity-jar в прокси:

```bash
./gradlew build && ./send.sh
```

## Структура проекта

```
SwordLink/
├── build.gradle          # общая конфигурация (Java 17, Lombok)
├── settings.gradle       # модули: velocity, spigot, util
├── send.sh               # копирование jar в локальные серверы
├── util/                 # SocketMessaging, VarInt, UnrealConfig
├── spigot/               # серверный плагин
│   └── src/main/java/ru/themixray/swordlink/spigot/
│       ├── SwordLinkInstance.java
│       ├── SocketMessagingImpl.java
│       ├── listener/     # зелья и команда /repot
│       ├── event/        # события выдачи инвентаря
│       └── util/         # сериализация предметов
└── velocity/             # плагин прокси (SQLite, синхронизация)
```
