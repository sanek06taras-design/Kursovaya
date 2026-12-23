# ТЗ

## Требования

- JDK 17, Maven multi-module (common, server, client), базовый пакет ru.course.minesweeper. Без сторонних библиотек (кроме JUnit 5 в test).
- GUI: Swing.
- Вся бизнес-логика только на сервере: генерация поля, расстановка мин, открытие клеток, каскад, победа/поражение, время, очки. Клиент только рисует полученный GameDto и отправляет действия.
- Хранилище только файловое (Java-сериализация). БД запрещены.
- Строгий MVC. На клиенте View (Swing) не содержит логики и не знает про сокеты.
- ООП: инкапсуляция, наследование, полиморфизм. Нельзя делать цепочки instanceof/switch по типу клетки или сложности.
- Транспорт: TCP-сокеты + ObjectOutputStream/ObjectInputStream, схема «1 запрос → 1 ответ», сервер сам ничего не шлет.

## Правила протокола (обязательны)

- Сначала new ObjectOutputStream + flush(), потом new ObjectInputStream.
- После каждого writeObject вызывай out.reset().
- На обеих сторонах ObjectInputFilter: "ru.course.minesweeper.common.**;java.lang.*;java.util.*;!*". Проверь тестом, что списки, Map и массивы проходят.
- Сервер: socket.setSoTimeout(300000); один поток на клиента (ExecutorService cached).
- По сети ходят только DTO и Request/Response из common.
- Массивы в record копируй (clone) в конструкторе и в геттере.
- Расположение мин не попадает в DTO, пока статус не WON/LOST.
- Клиент: сетевые вызовы только вне EDT (single-thread ExecutorService), обновление модели и UI через SwingUtilities.invokeLater. Таймер на клиенте (javax.swing.Timer) только интерполирует elapsedMillis от последнего ответа сервера. Истинное время считает сервер.

## common (контракт)

- DifficultyType (enum: BEGINNER, INTERMEDIATE, EXPERT, CUSTOM; displayName)
- GameStatus (enum: NOT_STARTED, IN_PROGRESS, WON, LOST)
- dto/CellVisualState (enum: HIDDEN, FLAGGED, OPENED, MINE, EXPLODED, WRONG_FLAG)
- dto/CellDto: record(CellVisualState state, int adjacentMines)
- dto/GameDto: record(GameStatus status, String difficultyName, int rows, int cols, int totalMines, int minesLeft, long elapsedMillis, int moves, int score, boolean newRecord, CellDto[] cells). Индекс = row*cols+col.
- dto/PlayerStatsDto: record(String nickname, int gamesPlayed, int gamesWon, Map<DifficultyType,Long> bestTimeMillis, boolean hasSavedGame)
- dto/LeaderboardEntryDto: record(int rank, String nickname, int score, long timeMillis, long finishedAtEpochMs)
- protocol/Request, Response: интерфейсы extends Serializable
- protocol/ErrorCode (enum: INVALID_NICKNAME, NOT_LOGGED_IN, NO_ACTIVE_GAME, INVALID_MOVE, GAME_FINISHED, INVALID_DIFFICULTY, NO_SAVED_GAME, STORAGE_ERROR, INTERNAL)
- protocol/request (records implements Request): LoginRequest(String nickname); NewGameRequest(DifficultyType type, int rows, int cols, int mines) // rows/cols/mines только для CUSTOM; OpenCellRequest(int row,int col); ToggleFlagRequest(int row,int col); ChordRequest(int row,int col); GetStateRequest(); SaveGameRequest(); LoadGameRequest(); GetLeaderboardRequest(DifficultyType type); GetProfileRequest(); LogoutRequest()
- protocol/response (records implements Response): ProfileResponse(PlayerStatsDto stats); GameResponse(GameDto game); LeaderboardResponse(DifficultyType type, List<LeaderboardEntryDto> entries); OkResponse(); ErrorResponse(ErrorCode code, String message)

## server

- ServerMain (args: port по умолчанию 5555, dataDir по умолчанию ./data)
- net/: GameServer, ClientHandler (Runnable), ClientContext (PlayerProfile + GameSession соединения; потокобезопасно), SerializationFilters
- controller/: RequestDispatcher (Map<Class<? extends Request>, RequestHandler<?>>, без switch), интерфейс RequestHandler<T extends Request> { Class<T> requestType(); Response handle(T req, ClientContext ctx); }, обработчики: Login, Logout, Profile, Leaderboard, NewGame, OpenCell, ToggleFlag, Chord, GetState, SaveGame, LoadGame. Игровые команды требуют логина (NOT_LOGGED_IN) и активной игры (NO_ACTIVE_GAME). GameException → ErrorResponse с нужным ErrorCode. Любое другое исключение → ErrorResponse(INTERNAL) + лог, сервер не падает.
- model/cell/: Cell (abstract), CellState (CLOSED, FLAGGED, OPENED), EmptyCell, NumberCell, MineCell
- model/difficulty/: Difficulty (abstract), BeginnerDifficulty 9x9/10, IntermediateDifficulty 16x16/40, ExpertDifficulty 16x30/99, CustomDifficulty (rows 5..24, cols 5..30, mines 1..rows*cols-9, isRanked()=false), DifficultyFactory.create(type, rows, cols, mines)
- model/board/: Board, Position (record), RevealContext (interface), MinePlacementStrategy (interface), RandomMinePlacement (принимает Random)
- model/game/: GameSession, GameSnapshot (Serializable memento), GameListener (onGameFinished)
- model/player/PlayerProfile (Serializable: nickname, gamesPlayed, gamesWon, bestTimes по сложностям, createdAt; recordGame(...); toDto())
- model/leaderboard/: LeaderboardEntry, Leaderboard (топ-10 на сложность; сортировка score ↓ затем time ↑; только ranked; add() возвращает true, если запись попала в топ)
- model/exception/: GameException extends RuntimeException; InvalidMoveException, GameFinishedException extend GameException; StorageException extends RuntimeException
- mapper/GameDtoMapper: GameSession → GameDto (без прямой работы с типами клеток, только cell.toDto)
- storage/: интерфейсы PlayerRepository, LeaderboardRepository, SaveGameRepository; FilePlayerRepository, FileLeaderboardRepository, FileSaveGameRepository; AtomicFileIO (временный файл + Files.move ATOMIC_MOVE, общий ReentrantLock); NicknameValidator (^[A-Za-zА-Яа-я0-9_]{3,16}$, защита от path traversal). Зависимости передаются через конструкторы (ручной DI в ServerMain), без статических синглтонов.

## client

- ClientMain (аргумент --mock включает MockServerGateway)
- model/: ClientModel (GameDto, PlayerStatsDto, leaderboard, lastError, ConnectionState; PropertyChangeSupport), ConnectionState (DISCONNECTED, CONNECTED, LOGGED_IN)
- view/: MainFrame (CardLayout + меню Игра/Рекорды/Профиль), ConnectPanel (host, port, nickname), GamePanel, TopBar (счетчик мин, таймер, кнопка новой игры), BoardPanel (extends JPanel, paintComponent; клетка 28 px; ЛКМ=open, ПКМ=flag, средняя кнопка или двойной клик по числу=chord), CellPainter (рисование без внешних картинок: цвет, цифры 1–8, флаг, мина, взрыв, неверный флаг), NewGameDialog (+custom поля), LeaderboardDialog (JTable, вкладки по сложности), ProfileDialog, интерфейс UserActionListener (onOpen, onFlag, onChord, onNewGame, onSave, onLoad, onShowLeaderboard, onShowProfile). По окончании игры диалог с результатом (время, очки, новый рекорд).
- controller/: GameController implements UserActionListener, AppController (подключение, логин, навигация). Сетевые вызовы только в single-thread ExecutorService; результат в модель через интерфейс UiExecutor (в приложении = SwingUtilities.invokeLater, в тестах синхронный).
- net/: ServerGateway { Response send(Request) throws ServerException; }, SocketServerGateway (synchronized send, reset(), фильтр), MockServerGateway (заглушка для GUI без сервера), ServerException
- В client нет импортов server.*. View не импортирует net.

## Полиморфизм и наследование (реализовать именно так)

Cell, шаблонный метод:

```java
public abstract class Cell {
    private final int row, col;
    private CellState state = CellState.CLOSED;
    protected Cell(int row, int col) {...}
    public final boolean open(RevealContext ctx) {
        if (state != CellState.CLOSED) return false;
        state = CellState.OPENED;
        ctx.onCellOpened(this);
        onOpened(ctx);
        return true;
    }
    public final boolean toggleFlag() { CLOSED<->FLAGGED, иначе false }
    protected abstract void onOpened(RevealContext ctx);
    public abstract boolean isMine();
    public abstract int getAdjacentMines();
    public abstract CellDto toDto(GameStatus status);
}
```

- EmptyCell.onOpened → ctx.expandFrom(row, col) (каскад); NumberCell хранит adjacentMines 1..8, onOpened пусто; MineCell.onOpened → ctx.onMineHit(this).
- toDto: MineCell: OPENED→EXPLODED; CLOSED и LOST→MINE; FLAGGED→FLAGGED; CLOSED и WON→FLAGGED; CLOSED и иначе→HIDDEN. Не-мины: FLAGGED и LOST→WRONG_FLAG; FLAGGED иначе→FLAGGED; OPENED→OPENED с числом; CLOSED→HIDDEN.

Difficulty:

```java
public abstract class Difficulty {
    private final int rows, cols, mines;
    protected Difficulty(int rows, int cols, int mines) {...}
    public final int getRows()/getCols()/getMines()
    public abstract DifficultyType getType();
    protected abstract int getScoreMultiplier(); // Beginner 1, Intermediate 3, Expert 6, Custom 0
    public boolean isRanked() { return true; }
    public final int calculateScore(long elapsedMillis) { return (int)(Math.max(0, 1000 - elapsedMillis/1000) * getScoreMultiplier()); }
}
```

Прочий полиморфизм: RequestHandler<T>, репозитории через интерфейсы, ServerGateway (Socket/Mock), MinePlacementStrategy.

Инкапсуляция: поля private; Board не отдает Cell[][] наружу; GameSession фасад над Board; DTO иммьютабельны; конструкторы валидируют вход.

## Правила игры (сервер)

- Мины расставляются при первом открытии. Безопасная зона: кликнутая клетка и ее 8 соседей. До первого клика поле состоит из EmptyCell. После расстановки Board пересоздает клетки нужных типов и переносит CellState (флаги до первого клика сохраняются).
- Каскад итеративный (ArrayDeque<Position>), без рекурсии.
- Chord: на открытой NumberCell, если число флагов вокруг равно числу, открыть все закрытые соседние клетки без флага (неверные флаги дают взрыв).
- Таймер стартует при первом открытии, считается на сервере (System.nanoTime + accumulatedMillis), останавливается при WON/LOST. В snapshot фиксируется elapsedMillis; при восстановлении таймер продолжается.
- Победа: все не-мины открыты; мины автоматически получают флаг.
- Поражение: открытая мина EXPLODED, остальные MINE, неверные флаги WRONG_FLAG.
- По окончании партии GameListener обновляет PlayerProfile (+save) и, если ranked и WON, Leaderboard (+save); выставляет newRecord и score в GameDto. Если сохраненная партия закончена, файл сохранения удаляется.
- Ход после окончания → ErrorResponse(GAME_FINISHED). Координаты вне поля → INVALID_MOVE.
- Игровые методы GameSession synchronized.
- Save: только при IN_PROGRESS, один слот на игрока. Load: нет файла → NO_SAVED_GAME; загруженная партия становится текущей.
- Файлы: data/players/<nick>.ser, data/leaderboard.ser, data/saves/<nick>.ser. Все Serializable классы с serialVersionUID.
