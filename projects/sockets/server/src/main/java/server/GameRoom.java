package server;

import java.util.Timer;
import java.util.TimerTask;

/**
 * Represents a single game room where two players play Piškvorky (Gomoku).
 */
public class GameRoom {
    private final String name;
    private Connection playerX;
    private Connection playerO;
    private final String[][] board = new String[15][15];
    private boolean isXTurn = true;
    private boolean gameStarted = false;
    private final Timer roomTimer = new Timer(true);
    private TimerTask currentTimerTask;
    private int currentTurnId = 0;

    /**
     * Initializes a new game room with the given name.
     * @param name Name of the room
     */
    public GameRoom(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /**
     * Adds a player to the room if it is not full.
     * @param connection The client connection
     * @return true if added, false if room is full
     */
    public synchronized boolean addPlayer(Connection connection) {
        if (playerX == null) {
            playerX = connection;
            return true;
        } else if (playerO == null) {
            playerO = connection;
            startGame();
            return true;
        }
        return false;
    }

    public synchronized void removePlayer(Connection connection) {
        boolean wasX = (playerX == connection);
        boolean wasO = (playerO == connection);

        if (wasX) {
            playerX = null;
        } else if (wasO) {
            playerO = null;
        }

        if (gameStarted && (wasX || wasO)) {
            Connection remaining = wasX ? playerO : playerX;
            if (remaining != null) {
                remaining.sendMessage("END DISCONNECT");
            }
            gameStarted = false;
            cancelTimer();
        }
    }

    private void cancelTimer() {
        if (currentTimerTask != null) {
            currentTimerTask.cancel();
            currentTimerTask = null;
        }
    }

    private synchronized void handleTimeout(int turnId) {
        if (!gameStarted || this.currentTurnId != turnId) return;
        Connection currentPlayer = isXTurn ? playerX : playerO;
        Connection waitingPlayer = isXTurn ? playerO : playerX;

        if (currentPlayer != null) {
            currentPlayer.sendMessage("END TIMEOUT_LOSE");
        }
        if (waitingPlayer != null) {
            waitingPlayer.sendMessage("END TIMEOUT_WIN");
        }
        gameStarted = false;
        cancelTimer();
    }

    private void startTimer() {
        cancelTimer();
        currentTurnId++;
        final int turnId = currentTurnId;
        currentTimerTask = new TimerTask() {
            @Override
            public void run() {
                handleTimeout(turnId);
            }
        };
        roomTimer.schedule(currentTimerTask, 60000);
    }

    public synchronized boolean isFull() {
        return playerX != null && playerO != null;
    }

    private void startGame() {
        gameStarted = true;
        playerX.sendMessage("START X");
        playerO.sendMessage("START O");
        playerX.sendMessage("TURN");
        startTimer();
    }

    /**
     * Processes a move from a player.
     * @param connection The player making the move
     * @param x The X coordinate
     * @param y The Y coordinate
     * @return true if valid move, false otherwise
     */
    public synchronized boolean playMove(Connection connection, int x, int y) {
        if (!gameStarted) return false;
        if (x < 0 || x >= 15 || y < 0 || y >= 15 || board[x][y] != null) return false;

        boolean isPlayerX = (connection == playerX);
        boolean isPlayerO = (connection == playerO);

        if ((isPlayerX && !isXTurn) || (isPlayerO && isXTurn)) {
            return false;
        }

        String symbol = isPlayerX ? "X" : "O";
        board[x][y] = symbol;

        if (checkWin(x, y, symbol)) {
            connection.sendMessage("UPDATE " + x + " " + y + " " + symbol + " WIN");
            connection.sendMessage("END WIN");
            Connection other = isPlayerX ? playerO : playerX;
            if (other != null) {
                other.sendMessage("UPDATE " + x + " " + y + " " + symbol + " WAIT");
                other.sendMessage("END LOSE");
            }
            gameStarted = false;
            cancelTimer();
        } else if (checkDraw()) {
            connection.sendMessage("UPDATE " + x + " " + y + " " + symbol + " DRAW");
            playerX.sendMessage("END DRAW");
            if (playerO != null) playerO.sendMessage("END DRAW");
            gameStarted = false;
            cancelTimer();
        } else {
            isXTurn = !isXTurn;
            Connection nextPlayer = isXTurn ? playerX : playerO;
            Connection waitPlayer = isXTurn ? playerO : playerX;

            if (nextPlayer != null) {
                nextPlayer.sendMessage("UPDATE " + x + " " + y + " " + symbol + " TURN");
            } else {
                waitPlayer.sendMessage("END DISCONNECT");
                gameStarted = false;
                cancelTimer();
                return true;
            }
            waitPlayer.sendMessage("UPDATE " + x + " " + y + " " + symbol + " WAIT");
            startTimer();
        }
        return true;
    }

    private boolean checkWin(int x, int y, String symbol) {
        return checkDirection(x, y, symbol, 1, 0) || // Horizontal
               checkDirection(x, y, symbol, 0, 1) || // Vertical
               checkDirection(x, y, symbol, 1, 1) || // Diagonal \
               checkDirection(x, y, symbol, 1, -1);  // Diagonal /
    }

    private boolean checkDirection(int x, int y, String symbol, int dx, int dy) {
        int count = 1;

        // Positive direction
        for (int i = 1; i < 5; i++) {
            int nx = x + i * dx;
            int ny = y + i * dy;
            if (nx >= 0 && nx < 15 && ny >= 0 && ny < 15 && symbol.equals(board[nx][ny])) {
                count++;
            } else {
                break;
            }
        }

        // Negative direction
        for (int i = 1; i < 5; i++) {
            int nx = x - i * dx;
            int ny = y - i * dy;
            if (nx >= 0 && nx < 15 && ny >= 0 && ny < 15 && symbol.equals(board[nx][ny])) {
                count++;
            } else {
                break;
            }
        }

        return count >= 5;
    }

    private boolean checkDraw() {
        for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) {
                if (board[i][j] == null) return false;
            }
        }
        return true;
    }
}
