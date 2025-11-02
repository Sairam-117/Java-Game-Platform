public class Board {

    // ' ' = empty, 'X' = player X, 'O' = player O
    private char[][] grid;
    public static final int SIZE = 3; // 3x3 board

    /**
     * Constructor: Initializes the 3x3 grid with empty spaces.
     */
    public Board() {
        grid = new char[SIZE][SIZE];
        // Loop through all cells and set them to empty
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                grid[i][j] = ' ';
            }
        }
    }

    /**
     * Prints the current state of the board to the console.
     */
    public void printBoard() {
        System.out.println("-------------");
        for (int i = 0; i < SIZE; i++) {
            System.out.print("| ");
            for (int j = 0; j < SIZE; j++) {
                System.out.print(grid[i][j] + " | ");
            }
            System.out.println();
            System.out.println("-------------");
        }
    }

    /**
     * Checks if the specified cell is empty.
     * @param row The row (0-2)
     * @param col The column (0-2)
     * @return true if the cell is empty (' '), false otherwise.
     */
    public boolean isCellEmpty(int row, int col) {
        return grid[row][col] == ' ';
    }

    /**
     * --- THIS IS THE NEW METHOD ---
     * Allows other classes to read the grid (e.g., for win checking).
     * @return The 2D char array representing the board.
     */
    public char[][] getGrid() {
        return grid;
    }

    /**
     * Places a player's mark on the board.
     * Assumes the move is valid (cell is empty).
     * @param row The row (0-2)
     * @param col The column (0-2)
     * @param playerMark 'X' or 'O'
     */
    public void placeMove(int row, int col, char playerMark) {
        grid[row][col] = playerMark;
    }

    /**
     * Checks if the board is completely full.
     * @return true if no empty cells (' ') are left, false otherwise.
     */
    public boolean isFull() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (grid[i][j] == ' ') {
                    return false; // Found an empty cell
                }
            }
        }
        return true; // No empty cells found
    }

    /**
     * Clears the board for a new game by resetting all cells to empty.
     */
    public void reset() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                grid[i][j] = ' ';
            }
        }
    }
}