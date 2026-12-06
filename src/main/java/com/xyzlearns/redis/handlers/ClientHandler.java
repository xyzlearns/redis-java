
package com.xyzlearns.redis.handlers;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

public class ClientHandler {

    private final Socket socket;
    private final InputStream inputStream;
    private final OutputStream outputStream;

    private volatile boolean subscribedMode = false;

    public ClientHandler(Socket socket) throws IOException {
        this.socket = socket;
        this.inputStream = socket.getInputStream();
        this.outputStream = socket.getOutputStream();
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

    public OutputStream getOutputStream() {
        return outputStream;
    }

    public void close() throws IOException {
        socket.close();
    }

    public synchronized void sendPubSubMessage(String channel, String message) throws IOException {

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
