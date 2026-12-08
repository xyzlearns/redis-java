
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

        // Parse CodeCrafters command-line arguments
        for (int i = 0; i + 1 < args.length; i += 2) {
            String key = args[i].replaceFirst("^--", "");
            String value = args[i + 1];

            config.setConfig(key, value);
        }

        // Initialize AOF directory and manifest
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

        // Replay AOF before accepting connections
        aofManager.executeCommands(dispatcher);

        RedisServer server = new RedisServer(
                6379,
                dispatcher,
                pubSubManager
        );

        server.start();
    }
}
