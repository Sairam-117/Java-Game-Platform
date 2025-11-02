import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Server {

    private static final int PORT = 12345;

    // Thread-safe list of all connected clients in the lobby
    private static ConcurrentHashMap<String, ClientHandler> clientsInLobby = new ConcurrentHashMap<>();

    // Holds all active, concurrent games
    private static List<GameSession> activeGames = new ArrayList<>();

    // Holds pending challenges
    private static ConcurrentHashMap<String, PendingChallenge> pendingChallenges = new ConcurrentHashMap<>();

    // List of available games
    private static final List<String> AVAILABLE_GAMES = Arrays.asList("TICTACTOE", "RPS", "QUIZ");

    public static void main(String[] args) {
        new Server().startServer();
    }

    public void startServer() {
        System.out.println("Game Server PLATFORM started on port " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client attempting to connect...");
                ClientHandler clientHandler = new ClientHandler(clientSocket, this);
                new Thread(clientHandler).start();
            }
        } catch (IOException e) {
            System.err.println("Error in server: " + e.getMessage());
        }
    }

    // --- Public API for Handlers ---

    public synchronized boolean joinLobby(String name, ClientHandler handler) {
        if (name.equalsIgnoreCase("AI") || clientsInLobby.containsKey(name) || name.equalsIgnoreCase("SERVER")) {
            return false; // Name taken or reserved
        }
        clientsInLobby.put(name, handler);
        System.out.println(name + " has joined the lobby.");
        broadcastToLobby(name + " has joined the lobby.");
        broadcastLobbyList();
        return true;
    }

    public synchronized void clientDisconnect(ClientHandler handler) {
        String playerName = handler.getPlayerName();
        if (playerName != null) {

            clientsInLobby.remove(playerName);
            pendingChallenges.remove(playerName);

            for (Map.Entry<String, PendingChallenge> entry : pendingChallenges.entrySet()) {
                if (entry.getValue().getChallenger() == handler) {
                    pendingChallenges.remove(entry.getKey());
                    if(entry.getValue().getTarget().isConnected()) {
                        entry.getValue().getTarget().sendMessage("MESSAGE Challenge from " + playerName + " was withdrawn.");
                    }
                }
            }

            System.out.println(playerName + " has disconnected.");
            broadcastToLobby(playerName + " has left the lobby.");
            broadcastLobbyList();

            if (handler.getCurrentGame() != null) {
                handler.getCurrentGame().getGame().forfeit(handler);
            }
        } else {
            System.out.println("An unnamed client disconnected before logging in.");
        }
    }

    public synchronized void handleMessage(String message, ClientHandler sender) {
        String[] parts = message.split(" ", 2);
        String command = parts[0].toUpperCase();

        // If in a game, all messages go to the game session
        if (sender.getCurrentGame() != null) {
            String move = (parts.length > 1) ? parts[1] : "";

            if (command.equals("MOVE")) {
                sender.getCurrentGame().getGame().handleMove(sender, move);
            } else if (command.equals("REPLAY")) {
                sender.getCurrentGame().getGame().handleReplayRequest(sender);
            } else if (command.equals("EXIT")) {
                sender.getCurrentGame().getGame().handleExitRequest(sender);
            } else {
                // Pass other commands (like R, P, S or quiz answers)
                sender.getCurrentGame().getGame().handleMove(sender, command);
            }
            return;
        }

        // If not in a game, listen for lobby commands
        switch (command) {
            case "GAMES":
                sender.sendMessage("MESSAGE Available games: " + String.join(", ", AVAILABLE_GAMES));
                break;
            case "LIST":
                broadcastLobbyList();
                break;
            case "CHALLENGE":
                handleChallenge(sender, parts[1]); // parts[1] is "targetName gameName"
                break;
            case "ACCEPT":
                handleAccept(sender, parts[1]); // parts[1] is "challengerName"
                break;
            default:
                sender.sendMessage("MESSAGE Unknown command. Available: GAMES, LIST, CHALLENGE, ACCEPT");
        }
    }

    // --- Lobby & Game Management ---

    private void handleChallenge(ClientHandler challenger, String message) {
        String[] parts = message.split(" ", 2);
        if (parts.length < 2) {
            challenger.sendMessage("MESSAGE Error: Use CHALLENGE <name> <game_name>");
            return;
        }

        String targetName = parts[0];
        String gameName = parts[1].toUpperCase();

        if (!AVAILABLE_GAMES.contains(gameName)) {
            challenger.sendMessage("MESSAGE Error: Game '" + gameName + "' is not available.");
            return;
        }

        if (targetName.equals(challenger.getPlayerName())) {
            challenger.sendMessage("MESSAGE You cannot challenge yourself.");
            return;
        }

        if (targetName.equalsIgnoreCase("AI")) {
            if (gameName.equals("QUIZ")) {
                challenger.sendMessage("MESSAGE The AI does not know how to play QUIZ. Try TICTACTOE or RPS.");
                return;
            }

            System.out.println("Starting AI game (" + gameName + ") for " + challenger.getPlayerName());
            clientsInLobby.remove(challenger.getPlayerName()); // Remove from lobby
            broadcastLobbyList();

            GameSession newGame = new GameSession(this, challenger, gameName);
            activeGames.add(newGame);
            newGame.startGame();
            return;
        }

        ClientHandler target = clientsInLobby.get(targetName);

        if (target == null) {
            challenger.sendMessage("MESSAGE Error: Player '" + targetName + "' not found in lobby.");
        } else {
            PendingChallenge challenge = new PendingChallenge(challenger, target, gameName);
            pendingChallenges.put(targetName, challenge);

            challenger.sendMessage("MESSAGE Challenge sent to " + targetName + " for " + gameName + ".");
            target.sendMessage("CHALLENGE_FROM " + challenger.getPlayerName() + " " + gameName);
        }
    }

    private void handleAccept(ClientHandler accepter, String challengerName) {
        PendingChallenge challenge = pendingChallenges.get(accepter.getPlayerName());

        if (challenge == null || !challenge.getChallenger().getPlayerName().equals(challengerName)) {
            accepter.sendMessage("MESSAGE Error: No pending challenge found from '" + challengerName + "'.");
            return;
        }

        pendingChallenges.remove(accepter.getPlayerName());
        ClientHandler challenger = challenge.getChallenger();

        if (!clientsInLobby.containsKey(challengerName)) {
            accepter.sendMessage("MESSAGE Error: Player '" + challengerName + "' is no longer in the lobby.");
            return;
        }

        clientsInLobby.remove(challengerName);
        clientsInLobby.remove(accepter.getPlayerName());
        broadcastLobbyList();

        System.out.println("Starting " + challenge.getGameName() + " between " + challengerName + " and " + accepter.getPlayerName());
        GameSession newGame = new GameSession(this, challenger, accepter, challenge.getGameName());
        activeGames.add(newGame);
        newGame.startGame();
    }

    public synchronized void endGame(GameSession game) {
        activeGames.remove(game);

        ClientHandler playerX = game.getPlayerX();
        if (playerX.isConnected()) {
            clientsInLobby.put(playerX.getPlayerName(), playerX);
            playerX.setCurrentGame(null, ' ');
        }

        if (!game.isAiGame()) {
            ClientHandler playerO = game.getPlayerO();
            if (playerO.isConnected()) {
                clientsInLobby.put(playerO.getPlayerName(), playerO);
                playerO.setCurrentGame(null, ' ');
            }
        }

        System.out.println("Game ended. Players returned to lobby.");
        broadcastLobbyList();
    }

    public void broadcastToLobby(String message) {
        for (ClientHandler client : clientsInLobby.values()) {
            client.sendMessage("MESSAGE " + message);
        }
    }

    public void broadcastLobbyList() {
        String lobbyList = "LOBBY_LIST " + String.join(",", clientsInLobby.keySet());
        for (ClientHandler client : clientsInLobby.values()) {
            client.sendMessage(lobbyList);
        }
    }
}