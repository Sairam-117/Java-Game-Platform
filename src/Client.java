import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class Client {

    private static final String SERVER_IP = "34.9.93.233"; // localhost
    private static final int SERVER_PORT = 12345;

    private static char playerMark = ' '; // We don't know our mark until we join a game

    public static void main(String[] args) {
        try {
            Socket socket = new Socket(SERVER_IP, SERVER_PORT);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            Scanner consoleScanner = new Scanner(System.in);

            // 1. Start a new thread to listen for messages from the server
            Thread serverListener = new Thread(() -> {
                try {
                    String serverMessage;
                    while ((serverMessage = in.readLine()) != null) {
                        handleServerMessage(serverMessage);
                    }
                } catch (IOException e) {
                    System.out.println("Lost connection to server.");
                }
            });
            serverListener.start();

            // 2. The main thread will read user input and send it to the server
            while (consoleScanner.hasNextLine()) {
                String userInput = consoleScanner.nextLine();
                out.println(userInput); // Send raw user input
            }

        } catch (IOException e) {
            System.err.println("Could not connect to server: " + e.getMessage());
        }
    }

    /**
     * Handles all incoming messages from the server and prints them
     */
    private static void handleServerMessage(String serverMessage) {
        String[] parts = serverMessage.split(" ", 2);
        String command = parts[0];
        String data = (parts.length > 1) ? parts[1] : "";

        switch(command) {
            case "WELCOME":
                // e.g., "WELCOME X You are Player X..."
                playerMark = data.charAt(0);
                System.out.println(data.substring(2)); // "You are Player X..."
                break;

            case "BOARD_UPDATE":
                printBoardFromString(data);
                break;

            case "MESSAGE":
                System.out.println(data); // General server message

                // Add a helper hint for the user
                if (data.contains("Game Over")) {
                    System.out.println(">>> Type 'REPLAY' for a rematch or 'EXIT' to return to lobby.");
                }

                // New hint for AI
                if (data.contains("Welcome to the lobby")) {
                    System.out.println(">>> To play, type 'CHALLENGE <name> <game>'");
                    System.out.println(">>> e.g., 'CHALLENGE " + "Bob" + " TICTACTOE'");
                    System.out.println(">>> To play the AI, type 'CHALLENGE AI TICTACTOE' or 'CHALLENGE AI RPS'");
                }

                // Original hint for TicTacToe
                if (data.contains("Use 'MOVE row col'")) {
                    System.out.println(">>> (e.g., 'MOVE 0 0' for top-left, 'MOVE 1 1' for middle)");
                }
                break;

            case "LOBBY_LIST":
                System.out.println("--- Players in Lobby ---");
                if (data.isEmpty()) {
                    System.out.println("(Empty)");
                } else {
                    String[] players = data.split(",");
                    for (String player : players) {
                        System.out.println("- " + player);
                    }
                }
                // Add AI to the list for visibility
                System.out.println("- AI (Bot)");
                System.out.println("--------------------------");
                break;

            case "CHALLENGE_FROM":
                // e.g., "CHALLENGE_FROM Alice TICTACTOE"
                String[] challengeParts = data.split(" ");
                String challenger = challengeParts[0];
                String gameName = challengeParts[1];
                System.out.println("!!! You have a challenge from " + challenger + " for a game of " + gameName + "!");
                System.out.println("!!! Type 'ACCEPT " + challenger + "' to play.");
                break;

            default:
                System.out.println(serverMessage);
        }
    }

    /**
     * Helper method to print the TicTacToe board.
     * Note: This only works well for TicTacToe.
     */
    private static void printBoardFromString(String boardString) {
        for (int i = 0; i < 20; i++) System.out.println();

        System.out.println("===== TIC-TAC-TOE =====");
        if (playerMark != ' ') {
            System.out.println("  You are Player " + playerMark + "\n");
        }
        System.out.println("    0   1   2"); // Column headers
        System.out.println("  -------------");
        for (int i = 0; i < 9; i++) {
            if (i % 3 == 0) System.out.print(i / 3 + " | "); // Row header
            System.out.print((boardString.charAt(i) == ' ' ? '-' : boardString.charAt(i)) + " | ");
            if ((i + 1) % 3 == 0) System.out.println("\n  -------------");
        }
        System.out.println();
    }
}