import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class Client {

    private static final String SERVER_IP = "127.0.0.1"; // localhost
    private static final int SERVER_PORT = 12345;

    private static char playerMark;

    public static void main(String[] args) {
        try {
            // 1. Connect to the server
            Socket socket = new Socket(SERVER_IP, SERVER_PORT);

            // 2. Set up streams to send/receive data
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            Scanner consoleScanner = new Scanner(System.in);

            // 3. Start a new thread to listen for messages from the server
            Thread serverListener = new Thread(() -> {
                try {
                    String serverMessage;
                    while ((serverMessage = in.readLine()) != null) {
                        // Parse the message based on our protocol
                        if (serverMessage.startsWith("WELCOME")) {
                            // "WELCOME X" or "WELCOME O"
                            playerMark = serverMessage.charAt(8);
                            System.out.println("You are Player " + playerMark + ".");

                        } else if (serverMessage.startsWith("BOARD_UPDATE")) {
                            // "BOARD_UPDATE -X-O--X-O"
                            String boardString = serverMessage.substring(13);
                            printBoardFromString(boardString);

                        } else if (serverMessage.startsWith("MESSAGE")) {
                            // "MESSAGE Some text"
                            System.out.println(serverMessage.substring(8));

                        } else {
                            // Handle other messages (or ignore)
                            System.out.println(serverMessage);
                        }
                    }
                } catch (IOException e) {
                    System.out.println("Lost connection to server.");
                }
            });
            serverListener.start();

            // 4. The main thread will read user moves and send them to the server
            System.out.println("Enter your moves as 'row col' (e.g., 0 1).");
            System.out.println("After a game, type 'REPLAY' to play again.");

            while (consoleScanner.hasNextLine()) {
                String userInput = consoleScanner.nextLine(); // e.g., "1 2" or "REPLAY"

                if (userInput.equalsIgnoreCase("REPLAY")) {
                    out.println("REPLAY");
                } else {
                    // Convert user input to our protocol format: "MOVE 1 2"
                    // We assume the user inputs coordinates
                    out.println("MOVE " + userInput);
                }
            }

        } catch (IOException e) {
            System.err.println("Could not connect to server: " + e.getMessage());
        }
    }

    /**
     * New: Helper method to print the board with coordinates and a "clear screen" effect.
     * @param boardString A 9-character string, e.g., "-X-O--X-O"
     */
    private static void printBoardFromString(String boardString) {
        // "Clear" the console by printing many blank lines
        for (int i = 0; i < 20; i++) {
            System.out.println();
        }

        System.out.println("===== TIC-TAC-TOE =====");
        System.out.println("  You are Player " + playerMark + "\n");
        System.out.println("    0   1   2"); // Column headers
        System.out.println("  -------------");
        for (int i = 0; i < 9; i++) {
            if (i % 3 == 0) {
                System.out.print(i / 3 + " | "); // Row header
            }

            // Use '-' for empty spaces
            System.out.print((boardString.charAt(i) == ' ' ? '-' : boardString.charAt(i)) + " | ");

            if ((i + 1) % 3 == 0) {
                System.out.println("\n  -------------");
            }
        }
        System.out.println(); // Add a blank line for spacing
    }
}