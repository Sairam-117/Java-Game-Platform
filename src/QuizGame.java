import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;

/**
 * A simple Quiz game module.
 */
public class QuizGame implements GameInterface {

    private GameSession session;
    private ClientHandler playerX;
    private ClientHandler playerO;

    // A simple, hardcoded question bank
    private static final Map<String, String> questions = new HashMap<>();
    static {
        questions.put("What is the capital of France? (A) Paris (B) London (C) Rome", "A");
        questions.put("What is 2 + 2? (A) 3 (B) 4 (C) 5", "B");
        questions.put("What color is the sky? (A) Green (B) Red (C) Blue", "C");
        questions.put("Which Java keyword is used to create a new object? (A) new (B) create (C) object", "A");
        questions.put("What is 10 / 2? (A) 8 (B) 2 (C) 5", "C");
    }
    private List<String> questionList;
    private int currentQuestionIndex = 0;

    private String answerX = null;
    private String answerO = null;
    private int scoreX = 0;
    private int scoreO = 0;
    private List<ClientHandler> replayVotes = new ArrayList<>(); // Now for REMATCH

    public QuizGame(GameSession session) {
        this.session = session;
        this.playerX = session.getPlayerX();
        this.playerO = session.getPlayerO();
        this.questionList = new ArrayList<>(questions.keySet());
    }

    @Override
    public void startGame() {
        // Reset scores and shuffle questions for a new game
        this.scoreX = 0;
        this.scoreO = 0;
        this.currentQuestionIndex = 0;
        Collections.shuffle(questionList); // Shuffle questions for variety

        session.broadcast("MESSAGE --- Welcome to the Java Quiz! ---");
        session.broadcast("MESSAGE Answer with the letter (e.g., 'A', 'B', 'C').");
        sendQuestion();
    }

    private void sendQuestion() {
        if (currentQuestionIndex >= questionList.size()) {
            announceWinner();
            return;
        }

        String question = questionList.get(currentQuestionIndex);
        session.broadcast("MESSAGE Question " + (currentQuestionIndex + 1) + ": " + question);
        answerX = null;
        answerO = null;
    }

    @Override
    public synchronized void handleMove(ClientHandler player, String message) {
        String answer = message.toUpperCase();
        if (answer.length() != 1 || !"ABC".contains(answer)) {
            player.sendMessage("MESSAGE Invalid answer. Just type the letter (A, B, or C).");
            return;
        }

        if (player == playerX) {
            if (answerX != null) {
                player.sendMessage("MESSAGE You already answered! Waiting for opponent.");
                return;
            }
            answerX = answer;
        } else {
            if (answerO != null) {
                player.sendMessage("MESSAGE You already answered! Waiting for opponent.");
                return;
            }
            answerO = answer;
        }

        player.sendMessage("MESSAGE You answered " + answer + ". Waiting for opponent...");

        // If both players have answered
        if (answerX != null && answerO != null) {
            checkAnswers();
        }
    }

    private void checkAnswers() {
        String correctAnswer = questions.get(questionList.get(currentQuestionIndex));

        session.broadcast("MESSAGE The correct answer was: " + correctAnswer);

        if (answerX.equals(correctAnswer)) {
            scoreX++;
            playerX.sendMessage("MESSAGE You were correct!");
        } else {
            playerX.sendMessage("MESSAGE You were incorrect.");
        }

        if (answerO.equals(correctAnswer)) {
            scoreO++;
            playerO.sendMessage("MESSAGE You were correct!");
        } else {
            playerO.sendMessage("MESSAGE You were incorrect.");
        }

        session.broadcast("MESSAGE Score: " + playerX.getPlayerName() + " - " + scoreX + " | " + playerO.getPlayerName() + " - " + scoreO);

        currentQuestionIndex++;

        // Wait 2 seconds before next question
        try { Thread.sleep(2000); } catch (InterruptedException e) {}

        sendQuestion();
    }

    private void announceWinner() {
        session.broadcast("MESSAGE --- Quiz Over! ---");
        String winnerName = "It's a draw!";
        if (scoreX > scoreO) {
            winnerName = playerX.getPlayerName() + " wins!";
        } else if (scoreO > scoreX) {
            winnerName = playerO.getPlayerName() + " wins!";
        }
        session.broadcast("MESSAGE " + winnerName);
        // CR3: The "Play again" message is now handled by Client.java
    }

    // --- FIX for CR3 ---
    // handleReplayRequest is now for a REMATCH
    @Override
    public synchronized void handleReplayRequest(ClientHandler player) {
        if (currentQuestionIndex < questionList.size()) {
            player.sendMessage("MESSAGE The quiz is not over yet!");
            return;
        }

        if (!replayVotes.contains(player)) {
            replayVotes.add(player);
            player.sendMessage("MESSAGE You voted for a rematch. Waiting for opponent...");
            session.getOpponent(player).sendMessage("MESSAGE Your opponent wants a rematch! Send 'REPLAY'.");
        }

        if (replayVotes.size() == 2) {
            session.broadcast("MESSAGE --- Starting new quiz! ---");
            replayVotes.clear();
            startGame(); // This will reset scores and shuffle questions
        }
    }

    // handleExitRequest is for QUITTING
    @Override
    public synchronized void handleExitRequest(ClientHandler player) {
        session.broadcast("MESSAGE " + player.getPlayerName() + " has voted to exit. Returning to lobby.");
        session.endGameAndReturnToLobby();
    }
    // --- End Fix ---

    @Override
    public synchronized void forfeit(ClientHandler forfeiter) {
        if (currentQuestionIndex >= questionList.size()) {
            session.endGameAndReturnToLobby();
            return;
        }

        session.broadcast("MESSAGE " + forfeiter.getPlayerName() + " disconnected. The quiz is over.");
        session.endGameAndReturnToLobby();
    }
}