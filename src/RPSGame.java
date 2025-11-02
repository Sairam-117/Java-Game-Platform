import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RPSGame implements GameInterface {

    private GameSession session;
    private ClientHandler playerX;
    private ClientHandler playerO; // null if AI game
    private boolean isAiGame;

    private String moveX = null;
    private String moveO = null;

    private int scoreX = 0;
    private int scoreO = 0;
    private List<ClientHandler> replayVotes = new ArrayList<>();
    private Random random = new Random();

    public RPSGame(GameSession session, boolean isAiGame) {
        this.session = session;
        this.playerX = session.getPlayerX();
        this.playerO = session.getPlayerO();
        this.isAiGame = isAiGame;
    }

    @Override
    public void startGame() {
        this.scoreX = 0;
        this.scoreO = 0;
        session.broadcast("MESSAGE --- Rock, Paper, Scissors ---");
        if (isAiGame) {
            session.broadcast("MESSAGE You are Player X. The AI is Player O.");
        }
        session.broadcast("MESSAGE Type 'R', 'P', or 'S' to make your move.");
        session.broadcast("MESSAGE First to 5 wins!");
    }

    @Override
    public synchronized void handleMove(ClientHandler player, String message) {
        String move = message.toUpperCase();

        if (!(move.equals("R") || move.equals("P") || move.equals("S"))) {
            if (move.startsWith("MOVE")) {
                player.sendMessage("MESSAGE Just type 'R', 'P', or 'S'.");
                return;
            }
            player.sendMessage("MESSAGE Invalid move. Type 'R', 'P', or 'S'.");
            return;
        }

        if (player == playerX) {
            if (moveX != null) {
                player.sendMessage("MESSAGE You already chose! Waiting...");
                return;
            }
            moveX = move;
        } else if (!isAiGame && player == playerO) {
            if (moveO != null) {
                player.sendMessage("MESSAGE You already chose! Waiting...");
                return;
            }
            moveO = move;
        }

        player.sendMessage("MESSAGE You chose " + move + ". Waiting for opponent...");

        // --- NEW AI LOGIC ---
        if (isAiGame && moveX != null) {
            // Human has moved, now AI moves
            int rand = random.nextInt(3);
            if (rand == 0) moveO = "R";
            else if (rand == 1) moveO = "P";
            else moveO = "S";

            session.broadcast("MESSAGE AI (Player O) has made its move.");
            checkRoundWinner();
        }
        // --- 2-Player Logic ---
        else if (!isAiGame && moveX != null && moveO != null) {
            checkRoundWinner();
        }
    }

    private void checkRoundWinner() {
        session.broadcast("MESSAGE " + playerX.getPlayerName() + " chose " + moveX);
        session.broadcast("MESSAGE " + (isAiGame ? "AI" : playerO.getPlayerName()) + " chose " + moveO);

        String winnerName = "";

        if (moveX.equals(moveO)) {
            session.broadcast("MESSAGE It's a draw!");
        } else if ((moveX.equals("R") && moveO.equals("S")) ||
                (moveX.equals("S") && moveO.equals("P")) ||
                (moveX.equals("P") && moveO.equals("R"))) {
            // Player X wins
            scoreX++;
            winnerName = playerX.getPlayerName();
            session.broadcast("MESSAGE " + winnerName + " wins this round!");
        } else {
            // Player O wins
            scoreO++;
            winnerName = isAiGame ? "AI" : playerO.getPlayerName();
            session.broadcast("MESSAGE " + winnerName + " wins this round!");
        }

        session.broadcast("MESSAGE Score: " + playerX.getPlayerName() + " - " + scoreX + " | " + (isAiGame ? "AI" : playerO.getPlayerName()) + " - " + scoreO);

        moveX = null;
        moveO = null;

        if (scoreX == 5 || scoreO == 5) {
            announceWinner(winnerName);
        } else {
            session.broadcast("MESSAGE --- Next Round ---");
            session.broadcast("MESSAGE Make your move (R, P, S).");
        }
    }

    private void announceWinner(String winnerName) {
        session.broadcast("MESSAGE --- Game Over! " + winnerName + " wins the match! ---");
    }

    @Override
    public synchronized void handleReplayRequest(ClientHandler player) {
        if (scoreX != 5 && scoreO != 5) {
            player.sendMessage("MESSAGE The match is not over yet!");
            return;
        }

        if (!replayVotes.contains(player)) {
            replayVotes.add(player); // Add the human's vote
        }

        if (isAiGame) {
            // AI always accepts a rematch
            session.broadcast("MESSAGE AI accepts! Starting new match...");
            replayVotes.clear();
            startGame();
        } else {
            player.sendMessage("MESSAGE You voted for a rematch. Waiting for opponent...");
            session.getOpponent(player).sendMessage("MESSAGE Your opponent wants a rematch! Send 'REPLAY'.");

            if (replayVotes.size() == 2) {
                session.broadcast("MESSAGE --- Starting new match! ---");
                replayVotes.clear();
                startGame();
            }
        }
    }

    @Override
    public synchronized void handleExitRequest(ClientHandler player) {
        session.broadcast("MESSAGE " + player.getPlayerName() + " has voted to exit. Returning to lobby.");
        session.endGameAndReturnToLobby();
    }

    @Override
    public synchronized void forfeit(ClientHandler forfeiter) {
        if (scoreX == 5 || scoreO == 5) {
            session.endGameAndReturnToLobby();
            return;
        }

        session.broadcast("MESSAGE " + forfeiter.getPlayerName() + " disconnected. The match is over.");
        session.endGameAndReturnToLobby();
    }
}