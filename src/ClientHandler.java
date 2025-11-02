import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private Socket clientSocket;
    private Server server;
    private PrintWriter out;
    private BufferedReader in;

    private String playerName;
    private GameSession currentGame = null;
    private char playerMark; // 'X' or 'O' in a game
    private boolean isConnected;

    public ClientHandler(Socket socket, Server server) {
        this.clientSocket = socket;
        this.server = server;
        this.isConnected = true;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            // Step 1: Login
            while(true) {
                out.println("MESSAGE Welcome! Please enter your name:");
                String name = in.readLine();
                if (name == null || name.trim().isEmpty() || name.contains(" ")) {
                    out.println("MESSAGE Invalid name. No spaces or blank names. Try again.");
                    continue;
                }
                if (server.joinLobby(name.trim(), this)) {
                    this.playerName = name.trim();
                    out.println("MESSAGE Welcome to the lobby, " + playerName + "!");
                    out.println("MESSAGE Commands: GAMES, LIST, CHALLENGE <name> <game>, ACCEPT <name>");
                    break;
                } else {
                    out.println("MESSAGE Name '" + name.trim() + "' is taken or invalid. Please try again.");
                }
            }

            // Step 2: Main Message Loop
            String inputLine;
            while (isConnected && (inputLine = in.readLine()) != null) {
                server.handleMessage(inputLine, this);
            }

        } catch (IOException e) {
            System.out.println("Client " + (playerName != null ? playerName : "") + " disconnected.");
        } finally {
            isConnected = false;
            server.clientDisconnect(this);
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // --- Public Methods ---
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    public String getPlayerName() { return playerName; }
    public GameSession getCurrentGame() { return currentGame; }
    public char getPlayerMark() { return playerMark; }
    public Server getServer() { return server; }
    public boolean isConnected() { return isConnected; }

    public void setCurrentGame(GameSession game, char mark) {
        this.currentGame = game;
        this.playerMark = mark;
        // Reset player mark if they are returning to lobby
        if (game == null) {
            this.playerMark = ' ';
        }
    }
}