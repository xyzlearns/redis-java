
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
}
