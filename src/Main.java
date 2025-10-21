import java.util.InputMismatchException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        // Create a new Game object
        Game game = new Game();
        // Create a Scanner object to read user input from the console
        Scanner scanner = new Scanner(System.in);

        System.out.println("--- Tic-Tac-Toe ---");
        System.out.println("Player X starts. Enter moves as 'row col' (e.g., '0 1').");

        // Main game loop. Continues as long as the game is not over.
        while (!game.isGameOver()) {
            // 1. Print the current board
            System.out.println("\nCurrent Board:");
            game.getBoard().printBoard();

            // 2. Get the current player
            char currentPlayer = game.getCurrentPlayer();
            System.out.println("Player " + currentPlayer + ", it's your turn.");
            System.out.print("Enter row (0-2) and column (0-2): ");

            try {
                // 3. Get user input for row and column
                int row = scanner.nextInt();
                int col = scanner.nextInt();

                // 4. Try to make the move
                boolean moveMade = game.makeMove(row, col);

                if (!moveMade) {
                    System.out.println("Invalid move! Cell might be taken or out of bounds. Try again.");
                }

            } catch (InputMismatchException e) {
                System.out.println("Invalid input! Please enter numbers only. Try again.");
                scanner.nextLine(); // Clear the bad input from the scanner
            }
        }

        // --- Game Over ---
        System.out.println("\n--- Game Over ---");

        // 5. Print the final board
        game.getBoard().printBoard();

        // 6. Announce the result
        char winner = game.getWinner();
        if (winner != ' ') {
            System.out.println("Congratulations! Player " + winner + " wins!");
        } else if (game.isDraw()) {
            System.out.println("It's a draw!");
        }

        // 7. Close the scanner
        scanner.close();
    }
}