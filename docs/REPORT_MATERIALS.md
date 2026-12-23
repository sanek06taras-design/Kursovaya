# Материалы для пояснительной записки (REPORT_MATERIALS)

## (а) Диаграммы классов PlantUML

### Иерархии `Cell` и `Difficulty`

```plantuml
@startuml
abstract class Cell {
  - row: int
  - col: int
  - state: CellState
  + open(ctx: RevealContext): boolean
  + toggleFlag(): boolean
  # {abstract} onOpened(ctx: RevealContext): void
  + {abstract} isMine(): boolean
  + {abstract} getAdjacentMines(): int
  + {abstract} toDto(status: GameStatus): CellDto
}

class EmptyCell {
  # onOpened(ctx: RevealContext): void
  + isMine(): boolean
  + getAdjacentMines(): int
  + toDto(status: GameStatus): CellDto
}

class NumberCell {
  - adjacentMines: int
  # onOpened(ctx: RevealContext): void
  + isMine(): boolean
  + getAdjacentMines(): int
  + toDto(status: GameStatus): CellDto
}

class MineCell {
  # onOpened(ctx: RevealContext): void
  + isMine(): boolean
  + getAdjacentMines(): int
  + toDto(status: GameStatus): CellDto
}

Cell <|-- EmptyCell
Cell <|-- NumberCell
Cell <|-- MineCell

abstract class Difficulty {
  - rows: int
  - cols: int
  - mines: int
  + getRows(): int
  + getCols(): int
  + getMines(): int
  + {abstract} getType(): DifficultyType
  # {abstract} getScoreMultiplier(): int
  + isRanked(): boolean
  + calculateScore(elapsedMillis: long): int
}

class BeginnerDifficulty
class IntermediateDifficulty
class ExpertDifficulty
class CustomDifficulty {
  + isRanked(): boolean
}

Difficulty <|-- BeginnerDifficulty
Difficulty <|-- IntermediateDifficulty
Difficulty <|-- ExpertDifficulty
Difficulty <|-- CustomDifficulty
@enduml
```

### Слои MVC клиента и сервера

```plantuml
@startuml
package "client.view" {
  interface UserActionListener
  class MainFrame
  class GamePanel
  class BoardPanel
  class TopBar
  class CellPainter
  class ConnectPanel
  class NewGameDialog
  class LeaderboardDialog
  class ProfileDialog
}

package "client.model" {
  class ClientModel
  enum ConnectionState
}

package "client.controller" {
  class AppController
  class GameController
  interface UiExecutor
}

package "client.net" {
  interface ServerGateway
  class SocketServerGateway
  class MockServerGateway
}

package "server.net" {
  class GameServer
  class ClientHandler
  class ClientContext
}

package "server.controller" {
  class RequestDispatcher
  interface RequestHandler
  class GameCompletionListenerFactory
}

package "server.model" {
  class GameSession
  class Board
  class PlayerProfile
  class Leaderboard
  class GameSnapshot
}

package "server.storage" {
  interface PlayerRepository
  interface LeaderboardRepository
  interface SaveGameRepository
  class AtomicFileIO
}

MainFrame --> ClientModel : PropertyChangeListener
GamePanel --> ClientModel : PropertyChangeListener
BoardPanel --> UserActionListener
GameController ..|> UserActionListener
AppController --> GameController
GameController --> ServerGateway
GameController --> ClientModel : via UiExecutor
SocketServerGateway ..|> ServerGateway
MockServerGateway ..|> ServerGateway

SocketServerGateway ..> GameServer : TCP Object Streams
GameServer --> ClientHandler
ClientHandler --> RequestDispatcher
RequestDispatcher --> RequestHandler
RequestHandler --> GameSession
GameSession --> Board
RequestHandler --> PlayerRepository
RequestHandler --> LeaderboardRepository
RequestHandler --> SaveGameRepository
@enduml
```

---

## (б) Принципы ООП в проекте

| Принцип ООП | Класс | Файл | Метод / элемент |
|---|---|---|---|
| Инкапсуляция | `Board` | `server/src/main/java/ru/course/minesweeper/server/model/board/Board.java` | Приватное поле `Cell[][] grid` не отдаётся наружу; доступ только через `openCell()`, `toggleFlag()`, `chord()`, `toCellDtos()` |
| Инкапсуляция | `GameDto` | `common/src/main/java/ru/course/minesweeper/common/dto/GameDto.java` | Защитное клонирование массива `cells.clone()` в компактном конструкторе и геттере `cells()` |
| Инкапсуляция | `GameSession` | `server/src/main/java/ru/course/minesweeper/server/model/game/GameSession.java` | Приватные поля таймера и статуса; все игровые методы `synchronized` (`openCell`, `toggleFlag`, `chord`, `snapshot`) |
| Инкапсуляция | `CustomDifficulty` | `server/src/main/java/ru/course/minesweeper/server/model/difficulty/CustomDifficulty.java` | Валидация границ `rows`, `cols`, `mines` в конструкторе (`validateRows`, `validateCols`, `validateMines`) |
| Наследование | `EmptyCell`, `NumberCell`, `MineCell` | `server/src/main/java/ru/course/minesweeper/server/model/cell/` | Наследуют `Cell` и переопределяют `onOpened(RevealContext)`, `isMine()`, `getAdjacentMines()`, `toDto(GameStatus)` |
| Наследование | `BeginnerDifficulty`, `IntermediateDifficulty`, `ExpertDifficulty`, `CustomDifficulty` | `server/src/main/java/ru/course/minesweeper/server/model/difficulty/` | Наследуют `Difficulty`, задавая размеры, `getType()`, `getScoreMultiplier()` и `isRanked()` |
| Наследование | `InvalidMoveException`, `GameFinishedException` | `server/src/main/java/ru/course/minesweeper/server/model/exception/` | Наследуют `GameException`, закрепляя код ошибки протокола (`INVALID_MOVE`, `GAME_FINISHED`) |
| Полиморфизм | `Cell.open(RevealContext)` и `Cell.toDto(GameStatus)` | `server/src/main/java/ru/course/minesweeper/server/model/cell/Cell.java` | Шаблонный метод `open()` вызывает полиморфный `onOpened()`; `Board.toCellDtos()` вызывает `cell.toDto(status)` без `instanceof`/`switch` |
| Полиморфизм | `RequestHandler<T>` и `RequestDispatcher` | `server/src/main/java/ru/course/minesweeper/server/controller/RequestDispatcher.java` | Диспетчеризация через `Map<Class<? extends Request>, RequestHandler<?>>` без `switch` |
| Полиморфизм | `ServerGateway` (`SocketServerGateway` / `MockServerGateway`) | `client/src/main/java/ru/course/minesweeper/client/net/ServerGateway.java` | Контроллер работает с интерфейсом `ServerGateway`, переключаясь между TCP и `--mock` |
| Полиморфизм | `MinePlacementStrategy` (`RandomMinePlacement` / тестовые лямбды) | `server/src/main/java/ru/course/minesweeper/server/model/board/MinePlacementStrategy.java` | Подмена алгоритма расстановки мин в `GameSession` и тестах |

---

## (в) Таблица протокола: `Request → Response → ошибки`

| Запрос (`Request`) | Успешный ответ (`Response`) | Возможные `ErrorCode` |
|---|---|---|
| `LoginRequest(nickname)` | `ProfileResponse(stats)` | `INVALID_NICKNAME`, `STORAGE_ERROR`, `INTERNAL` |
| `LogoutRequest()` | `OkResponse()` | `INTERNAL` |
| `GetProfileRequest()` | `ProfileResponse(stats)` | `NOT_LOGGED_IN`, `STORAGE_ERROR`, `INTERNAL` |
| `GetLeaderboardRequest(type)` | `LeaderboardResponse(type, entries)` | `NOT_LOGGED_IN`, `INVALID_DIFFICULTY`, `STORAGE_ERROR`, `INTERNAL` |
| `NewGameRequest(type, rows, cols, mines)` | `GameResponse(game)` | `NOT_LOGGED_IN`, `INVALID_DIFFICULTY`, `INTERNAL` |
| `OpenCellRequest(row, col)` | `GameResponse(game)` | `NOT_LOGGED_IN`, `NO_ACTIVE_GAME`, `INVALID_MOVE`, `GAME_FINISHED`, `STORAGE_ERROR`, `INTERNAL` |
| `ToggleFlagRequest(row, col)` | `GameResponse(game)` | `NOT_LOGGED_IN`, `NO_ACTIVE_GAME`, `INVALID_MOVE`, `GAME_FINISHED`, `INTERNAL` |
| `ChordRequest(row, col)` | `GameResponse(game)` | `NOT_LOGGED_IN`, `NO_ACTIVE_GAME`, `INVALID_MOVE`, `GAME_FINISHED`, `STORAGE_ERROR`, `INTERNAL` |
| `GetStateRequest()` | `GameResponse(game)` | `NOT_LOGGED_IN`, `NO_ACTIVE_GAME`, `INTERNAL` |
| `SaveGameRequest()` | `OkResponse()` | `NOT_LOGGED_IN`, `NO_ACTIVE_GAME`, `INVALID_MOVE`, `STORAGE_ERROR`, `INTERNAL` |
| `LoadGameRequest()` | `GameResponse(game)` | `NOT_LOGGED_IN`, `NO_SAVED_GAME`, `STORAGE_ERROR`, `INTERNAL` |

---

## (г) Последовательность сообщений для сценария «Победа»

```plantuml
@startuml
actor Пользователь
participant "Swing View\n(BoardPanel / MainFrame)" as View
participant "GameController\n(single-thread executor)" as Ctrl
participant "SocketServerGateway" as Net
participant "Server\n(ClientHandler / Dispatcher)" as Srv
participant "Storage\n(File*Repository)" as Store

Пользователь -> View : Вход (nickname)
View -> Ctrl : connectAndLogin()
Ctrl -> Net : send(LoginRequest)
Net -> Srv : LoginRequest
Srv -> Store : findByNickname / save
Srv --> Net : ProfileResponse
Net --> Ctrl : ProfileResponse

Ctrl -> Net : send(NewGameRequest(BEGINNER))
Net -> Srv : NewGameRequest
Srv --> Net : GameResponse(NOT_STARTED)
Net --> Ctrl : GameResponse
Ctrl -> View : UiExecutor -> ClientModel.setCurrentGame()

Пользователь -> View : ЛКМ по клетке (r, c)
View -> Ctrl : onOpen(r, c)
Ctrl -> Net : send(OpenCellRequest(r, c))
Net -> Srv : OpenCellRequest
note right of Srv
  1-й клик: расстановка мин (3x3 safe),
  старт таймера, итеративный каскад
end note
Srv --> Net : GameResponse(IN_PROGRESS)
Net --> Ctrl : GameResponse
Ctrl -> View : UiExecutor -> перерисовка BoardPanel + TopBar

... Ходы open / flag / chord до открытия последней безопасной клетки ...

Пользователь -> View : Последний безопасный ход
View -> Ctrl : onOpen(rLast, cLast)
Ctrl -> Net : send(OpenCellRequest)
Net -> Srv : OpenCellRequest
note right of Srv
  Все не-мины открыты:
  - остановка таймера, flagAllMines()
  - статус WON, расчёт score
  - GameListener обновляет профиль и лидерборд
end note
Srv -> Store : save(PlayerProfile), save(Leaderboard)
Srv --> Net : GameResponse(WON, score, newRecord=true)
Net --> Ctrl : GameResponse
Ctrl -> View : UiExecutor -> диалог победы (время, очки, новый рекорд)
@enduml
```

---

## (д) Файлы хранилища и их содержимое

Все файлы записываются атомарно через `AtomicFileIO` (временный файл `.tmp-*.ser` + `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)` под общим `ReentrantLock`).

| Путь файла | Сериализуемый класс | Содержимое |
|---|---|---|
| `data/players/<nick>.ser` | `PlayerProfile` (`serialVersionUID = 1L`) | `nickname`, `createdAt`, `gamesPlayed`, `gamesWon`, `Map<DifficultyType, Long> bestTimes` |
| `data/leaderboard.ser` | `Leaderboard` (`serialVersionUID = 1L`) | `Map<DifficultyType, List<LeaderboardEntry>>` (топ-10 на каждую рейтинговую сложность: `nickname`, `score`, `timeMillis`, `finishedAtEpochMs`) |
| `data/saves/<nick>.ser` | `GameSnapshot` (`serialVersionUID = 1L`) | `difficultyType`, `rows`, `cols`, `totalMines`, `status`, `elapsedMillis`, `moves`, `minesPlaced`, `boolean[][] mineMask`, `CellState[][] cellStates` |
