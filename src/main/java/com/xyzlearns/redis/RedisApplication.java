package com.xyzlearns.redis;

import com.xyzlearns.redis.command.CommandDispatcher;
import com.xyzlearns.redis.config.RedisConfig;
import com.xyzlearns.redis.persistence.aof.AofManager;
import com.xyzlearns.redis.pubsub.PubSubManager;
import com.xyzlearns.redis.server.RedisServer;
import com.xyzlearns.redis.storage.RedisDatabase;

import java.io.IOException;

public class RedisApplication {

    public static void main(String[] args) throws IOException {

        RedisConfig config = new RedisConfig();
        config.reload();

        RedisDatabase database = new RedisDatabase();
        PubSubManager pubSubManager = new PubSubManager();
        AofManager aofManager = new AofManager(config);

        CommandDispatcher dispatcher = new CommandDispatcher(
                database,
                aofManager,
                pubSubManager,
                config
        );

        // Recover persisted commands before starting the server
        aofManager.executeCommands(dispatcher);

        RedisServer server = new RedisServer(
                6379,
                dispatcher,
                pubSubManager
        );

        server.start();
    }
}