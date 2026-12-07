package com.xyzlearns.redis.server;

import com.xyzlearns.redis.command.CommandDispatcher;
import com.xyzlearns.redis.pubsub.PubSubManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class RedisServer {

    private final int port;
    private final CommandDispatcher dispatcher;
    private final PubSubManager pubSubManager;

    public RedisServer(int port, CommandDispatcher dispatcher, PubSubManager pubSubManager
    ) {
        this.port = port;
        this.dispatcher = dispatcher;
        this.pubSubManager = pubSubManager;
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Redis server running on port " + port);

            while (true) {
                Socket socket = serverSocket.accept();

                ClientConnection client = new ClientConnection(socket, dispatcher, pubSubManager);

                new Thread(client).start();
            }
        }
    }
}