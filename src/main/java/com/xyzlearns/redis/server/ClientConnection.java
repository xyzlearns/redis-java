
package com.xyzlearns.redis.server;

import com.xyzlearns.redis.command.CommandDispatcher;
import com.xyzlearns.redis.pubsub.PubSubManager;
import com.xyzlearns.redis.utils.RespParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ClientConnection implements Runnable {

    private final Socket socket;
    private final InputStream inputStream;
    private final OutputStream outputStream;
    private final CommandDispatcher dispatcher;
    private final PubSubManager pubSubManager;
    private final List<List<String>> transactionQueue = new ArrayList<>();
    private volatile boolean subscribedMode = false;
    private volatile boolean multiMode = false;

    public ClientConnection(
            Socket socket,
            CommandDispatcher dispatcher,
            PubSubManager pubSubManager
    ) throws IOException {

        this.socket = socket;
        this.inputStream = socket.getInputStream();
        this.outputStream = socket.getOutputStream();
        this.dispatcher = dispatcher;
        this.pubSubManager = pubSubManager;
    }

    @Override
    public void run() {

        RespParser parser = new RespParser();

        try {
            while (!socket.isClosed()) {

                List<String> command = parser.respParser(inputStream);

                // Client disconnected
                if (command == null) {
                    break;
                }

                if (command.isEmpty()) {
                    continue;
                }

                // Execute command
                dispatcher.execute(command, outputStream, this, true
                );
            }

        } catch (IOException e) {
            System.out.println("Client connection error: " + e.getMessage());

        } finally {
            try {
                pubSubManager.removeClient(this);
            } catch (Exception ignored) {
            }

            try {
                close();
            } catch (IOException ignored) {
            }
        }
    }

    public boolean isSubscribedMode() {
        return subscribedMode;
    }

    public void enterSubscribedMode() {
        this.subscribedMode = true;
    }

    public void exitSubscribedMode() {
        this.subscribedMode = false;
    }

    public boolean isMultiMode(){
        return multiMode;
    }

    public void enterMultiMode(){
        this.multiMode = true;
    }

    public void exitMultiMode(){
        this.multiMode = false;
    }

    public OutputStream getOutputStream() {
        return outputStream;
    }

    public void close() throws IOException {
        socket.close();
    }

    public void queueCommand(List<String> args) {
        transactionQueue.add(new ArrayList<>(args));
    }

    public List<List<String>> getTransactionQueue() {
        return new ArrayList<>(transactionQueue);
    }

    public void clearTransactionQueue() {
        transactionQueue.clear();
    }

    public synchronized void sendPubSubMessage(
            String channel,
            String message
    ) throws IOException {

        StringBuilder response = new StringBuilder();

        response.append("*3\r\n");
        response.append("$7\r\nmessage\r\n");

        byte[] channelBytes = channel.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        response.append("$").append(channelBytes.length).append("\r\n");
        response.append(channel).append("\r\n");

        byte[] messageBytes = message.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        response.append("$").append(messageBytes.length).append("\r\n");
        response.append(message).append("\r\n");

        outputStream.write(response.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        outputStream.flush();
    }
}
