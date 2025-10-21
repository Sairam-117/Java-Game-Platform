public class Game {

    private Board board;
    private char currentPlayer;
    private char winner;

    /**
     * Constructor: Initializes the game.
     */
    public Game() {
        board = new Board(); // Creates a new Board object
        currentPlayer = 'X'; // X always starts
        winner = ' '; // ' ' means no winner yet
    }

    /**
     * Resets the game for a new round.
     * Clears the board, resets the winner, and sets the current player back to 'X'.
     */
    public void reset() {
        board.reset();
        currentPlayer = 'X';
        winner = ' ';
    }

    /**
     * Gets the current board object.
     * @return The Board object.
     */
    public Board getBoard() {
        return board;
    }

    /**
     * Gets the mark of the current player.
     * @return 'X' or 'O'
     */
    public char getCurrentPlayer() {
        return currentPlayer;
    }

    /**
     * Attempts to make a move.
     * @param row The row (0-2)
     * @param col The column (0-2)
     * @return true if the move was valid and made, false otherwise.
     */
    public boolean makeMove(int row, int col) {
        // Check if the move is valid (within bounds and cell is empty)
        if (row < 0 || row >= Board.SIZE || col < 0 || col >= Board.SIZE || !board.isCellEmpty(row, col)) {
            return false; // Invalid move
        }

        // Place the mark on the board
        board.placeMove(row, col, currentPlayer);

        // Check if this move resulted in a win
        if (checkWinner()) { // We use the new checkWinner()
            winner = currentPlayer;
        }

        // Switch to the other player for the next turn
        switchPlayer();

        return true; // Valid move
    }

    /**
     * Switches the current player from 'X' to 'O' or vice-versa.
     */
    private void switchPlayer() {
        if (currentPlayer == 'X') {
            currentPlayer = 'O';
        } else {
            currentPlayer = 'X';
        }
    }

    // --- NEW/UPDATED WINNER LOGIC ---

    /**
     * Checks the entire board for a winner.
     * This is more robust and useful for the AI.
     * @return true if there is a winner, false otherwise.
     */
    public boolean checkWinner() {
        char[][] grid = board.getGrid();

        // Check rows and columns
        for (int i = 0; i < Board.SIZE; i++) {
            if (grid[i][0] != ' ' && grid[i][0] == grid[i][1] && grid[i][1] == grid[i][2]) {
                return true; // Row win
            }
            if (grid[0][i] != ' ' && grid[0][i] == grid[1][i] && grid[1][i] == grid[2][i]) {
                return true; // Column win
            }
        }

        // Check diagonals
        if (grid[0][0] != ' ' && grid[0][0] == grid[1][1] && grid[1][1] == grid[2][2]) {
            return true; // Main diagonal win
        }
        if (grid[0][2] != ' ' && grid[0][2] == grid[1][1] && grid[1][1] == grid[2][0]) {
            return true; // Anti-diagonal win
        }

        return false;
    }


    /**
     * Gets the winner of the game.
     * @return 'X', 'O', or ' ' if no winner yet.
     */
    public char getWinner() {
        return winner;
    }

    /**
     * Checks if the game is a draw (board is full and no winner).
     * @return true if the game is a draw, false otherwise.
     */
    public boolean isDraw() {
        return board.isFull() && winner == ' ';
    }

    /**
     * Checks if the game is over (either a win or a draw).
     * @return true if the game is over, false otherwise.
     */
    public boolean isGameOver() {
        // We must check for a winner first, as checkWinner() only sets on a move.
        // This is a safety check.
        return checkWinner() || board.isFull();
    }

    // --- AI MINIMAX LOGIC ---
    // This is the "brain"

    /**
     * Public method to find the best possible move for the AI.
     * @return An array [row, col] of the best move.
     */
    public int[] findBestMove() {
        int bestScore = Integer.MIN_VALUE;
        int[] bestMove = {-1, -1};
        char[][] grid = board.getGrid();

        // Iterate through all empty cells
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                if (grid[i][j] == ' ') {
                    // Make the hypothetical move
                    grid[i][j] = 'O'; // AI is always 'O'

                    // Call minimax on this move
                    int score = minimax(grid, 0, false);

                    // Undo the move
                    grid[i][j] = ' ';

                    // If this move is better than the current best, update
                    if (score > bestScore) {
                        bestScore = score;
                        bestMove[0] = i;
                        bestMove[1] = j;
                    }
                }
            }
        }
        return bestMove;
    }

    /**
     * The Minimax algorithm.
     * @param grid The current board state.
     * @param depth The current depth of recursion.
     * @param isMaximizing true if it's AI's turn (O), false if it's Human's turn (X).
     * @return The score of the board state.
     */
    private int minimax(char[][] grid, int depth, boolean isMaximizing) {
        // Check for terminal states (win/lose/draw)
        int score = evaluateBoard(grid);

        // If 'O' wins, return 10
        if (score == 10) return score - depth;
        // If 'X' wins, return -10
        if (score == -10) return score + depth;
        // If it's a draw, return 0
        if (isBoardFull(grid)) return 0;

        // --- Recursive Part ---

        if (isMaximizing) { // AI's turn (O) - We want to MAXIMIZE the score
            int best = Integer.MIN_VALUE;
            for (int i = 0; i < Board.SIZE; i++) {
                for (int j = 0; j < Board.SIZE; j++) {
                    if (grid[i][j] == ' ') {
                        grid[i][j] = 'O';
                        best = Math.max(best, minimax(grid, depth + 1, false));
                        grid[i][j] = ' ';
                    }
                }
            }
            return best;
        } else { // Human's turn (X) - We want to MINIMIZE the score
            int best = Integer.MAX_VALUE;
            for (int i = 0; i < Board.SIZE; i++) {
                for (int j = 0; j < Board.SIZE; j++) {
                    if (grid[i][j] == ' ') {
                        grid[i][j] = 'X';
                        best = Math.min(best, minimax(grid, depth + 1, true));
                        grid[i][j] = ' ';
                    }
                }
            }
            return best;
        }
    }

    /**
     * A helper for Minimax to check the score of a hypothetical board.
     * @return 10 for AI (O) win, -10 for Human (X) win, 0 for no winner.
     */
    private int evaluateBoard(char[][] grid) {
        // Check rows and columns
        for (int i = 0; i < Board.SIZE; i++) {
            if (grid[i][0] != ' ' && grid[i][0] == grid[i][1] && grid[i][1] == grid[i][2]) {
                return (grid[i][0] == 'O') ? 10 : -10;
            }
            if (grid[0][i] != ' ' && grid[0][i] == grid[1][i] && grid[1][i] == grid[2][i]) {
                return (grid[0][i] == 'O') ? 10 : -10;
            }
        }
        // Check diagonals
        if (grid[0][0] != ' ' && grid[0][0] == grid[1][1] && grid[1][1] == grid[2][2]) {
            return (grid[0][0] == 'O') ? 10 : -10;
        }
        if (grid[0][2] != ' ' && grid[0][2] == grid[1][1] && grid[1][1] == grid[2][0]) {
            return (grid[0][2] == 'O') ? 10 : -10;
        }
        return 0; // No winner
    }

    /**
     * A helper for Minimax to check if a hypothetical board is full.
     */
    private boolean isBoardFull(char[][] grid) {
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                if (grid[i][j] == ' ') return false;
            }
        }
        return true;
    }
}