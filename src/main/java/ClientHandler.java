import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ClientHandler implements Runnable{

    public static List<ClientHandler> clientHandlers = new CopyOnWriteArrayList<>();
    private static int nextId = 1;
    private final int clientId = nextId++;
    private Socket socket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    private String clientUsername;

    public ClientHandler(Socket socket) {
        try {
            this.socket = socket;
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
            this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.clientUsername = bufferedReader.readLine();
            if (clientUsername == null) {
                return;
            }
            clientUsername += "#" + clientId;
            sendMessage("SERVER: Ваше имя в чате: " + clientUsername);
            clientHandlers.add(this);
            broadcastMessage("SERVER: " + clientUsername + " подключился");
        } catch (IOException e) {
            closeEverything(socket, bufferedReader, bufferedWriter);
        }
    }

    @Override
    public void run() {
        String messageFromClient;

        while (socket.isConnected()) {
            try {
                messageFromClient = bufferedReader.readLine();
                if (messageFromClient == null) {
                    closeEverything(socket, bufferedReader, bufferedWriter);
                    break;
                }
                broadcastMessage(clientUsername + ": " + messageFromClient);
            } catch (IOException e) {
                closeEverything(socket, bufferedReader, bufferedWriter);
                break;
            }
        }
    }

    public void broadcastMessage(String messageToSend) {
        for (ClientHandler recipient : clientHandlers) {
            if (recipient.clientId != this.clientId) {
                try {
                    recipient.sendMessage(messageToSend);
                } catch (IOException e) {
                    recipient.closeEverything(recipient.socket, recipient.bufferedReader, recipient.bufferedWriter);
                }
            }
        }
    }

    private synchronized void sendMessage(String message) throws IOException {
        bufferedWriter.write(message);
        bufferedWriter.newLine();
        bufferedWriter.flush();
    }

    public void removeClientHandler() {
        if (clientHandlers.remove(this)) {
            broadcastMessage("SERVER: " + clientUsername + " вышел");
        }
    }

    public void closeEverything(Socket socket, BufferedReader bufferedReader, BufferedWriter bufferedWriter) {
        removeClientHandler();
        try {
            if (bufferedReader != null) {
                bufferedReader.close();
            }
            if (bufferedWriter != null) {
                bufferedWriter.close();
            }
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
