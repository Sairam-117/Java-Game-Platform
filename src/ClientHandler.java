import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * This class handles a single client connection in its own thread.
 * It implements Runnable, which means its 'run' method will be executed
 * by a new thread.
 */
public class ClientHandler implements Runnable {

    private Socket clientSocket;
    private Server server; // A reference back to the main server
    private PrintWriter out; // Used to send messages to the client
    private BufferedReader in; // Used to read messages from the client

    private char playerMark; // 'X' or 'O'

    /**
     * Constructor.
     * @param socket The client's socket connection.
     * @param server The main server instance.
     * @param playerMark The mark assigned to this client ('X' or 'O').
     */
    public ClientHandler(Socket socket, Server server, char playerMark) {
        this.clientSocket = socket;
        this.server = server;
        this.playerMark = playerMark;
    }

    @Override
    public void run() {
        try {
            // 1. Set up the input and output streams for communication
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            String inputLine;
            // 2. The main listener loop:
            //    Keep reading messages from the client as long as the connection is open.
            while ((inputLine = in.readLine()) != null) {
                // 3. Pass the received message to the main server to handle
                server.handleMessage(inputLine, this);
            }

        } catch (IOException e) {
            // This usually happens when a client disconnects.
            System.out.println("Client " + playerMark + " disconnected: " + clientSocket.getInetAddress());
        } finally {
            // 4. Cleanup: Close the streams and socket when the client disconnects.
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            // Optional: We should also remove this client from the server's list.
        }
    }

    /**
     * Sends a message to this specific client.
     * @param message The message to send.
     */
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    /**
     * Gets the player mark for this client.
     * @return 'X' or 'O'
     */
    public char getPlayerMark() {
        return playerMark;
    }
}