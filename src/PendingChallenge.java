/**
 * Helper class to hold a pending challenge.
 */
public class PendingChallenge {
    private ClientHandler challenger;
    private ClientHandler target;
    private String gameName;

    public PendingChallenge(ClientHandler c, ClientHandler t, String g) {
        this.challenger = c;
        this.target = t;
        this.gameName = g;
    }

    public ClientHandler getChallenger() { return challenger; }
    public ClientHandler getTarget() { return target; }
    public String getGameName() { return gameName; }
}