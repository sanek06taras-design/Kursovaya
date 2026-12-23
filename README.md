# Курсовая работа «Сапёр» (Клиент-Сервер, MVC, Java 17)

Многомодульное клиент-серверное приложение «Сапёр» на Java 17 с графическим интерфейсом Swing, TCP-протоколом поверх Java-сериализации и файловым хранилищем.

## Требования

- **JDK 17** (проверено на OpenJDK 17.0.21)
- **Apache Maven 3.9+**
- Сторонние библиотеки не используются (кроме **JUnit 5** в `test`).

## Сборка

Из корня проекта:

```bash
mvn clean package
```

В результате собираются исполняемые fat-JAR файлы:
- `server/target/server.jar` (main-класс `ru.course.minesweeper.server.ServerMain`)
- `client/target/client.jar` (main-класс `ru.course.minesweeper.client.ClientMain`)

## Запуск

### 1. Сервер

```bash
java -jar server/target/server.jar 5555 ./data
```

Аргументы опциональны:
- `port` — порт TCP-сервера (по умолчанию `5555`);
- `dataDir` — каталог файлового хранилища (по умолчанию `./data`).

### 2. Клиент

Подключение к реальному серверу:

```bash
java -jar client/target/client.jar
```

Автономный режим с локальной заглушкой (`MockServerGateway`, без запущенного сервера):

```bash
java -jar client/target/client.jar --mock
```

## Структура проекта

```text
minesweeper/
├── pom.xml                  # Parent POM (multi-module, Java 17, JUnit 5, shade)
├── common/                  # Общий контракт: enum, DTO, Request/Response
├── server/                  # Сервер: модель, маппер, TCP-сеть, контроллеры, хранилище
├── client/                  # Клиент: Swing GUI (View), ClientModel, контроллеры, ServerGateway
├── docs/
│   ├── SPEC.md              # Техническое задание
│   ├── DECISIONS.md         # Архитектурные решения
│   └── REPORT_MATERIALS.md  # Материалы для пояснительной записки (PlantUML, таблицы)
└── README.md
```

## Где лежат данные

Сервер хранит все данные исключительно в файлах Java-сериализации внутри `dataDir` (по умолчанию `./data`, БД не используются):

- `data/players/<nick>.ser` — сериализованный профиль игрока (`PlayerProfile`);
- `data/leaderboard.ser` — сериализованная таблица рекордов (`Leaderboard`, топ-10 на каждую рейтинговую сложность);
- `data/saves/<nick>.ser` — сериализованный снимок незавершённой партии (`GameSnapshot`, один слот на игрока; удаляется после завершения загруженной партии).
