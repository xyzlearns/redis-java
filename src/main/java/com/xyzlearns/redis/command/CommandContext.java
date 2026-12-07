
package com.xyzlearns.redis.command;

import com.xyzlearns.redis.config.RedisConfig;
import com.xyzlearns.redis.storage.RedisDatabase;
import com.xyzlearns.redis.persistence.aof.AofManager;
import com.xyzlearns.redis.pubsub.PubSubManager;
import com.xyzlearns.redis.server.ClientConnection;

public class CommandContext {

    private final RedisDatabase database;
    private final ClientConnection client;
    private final AofManager aofManager;
    private final PubSubManager pubSubManager;
    private final RedisConfig redisConfig;
    private final boolean persist;

    public CommandContext(
            RedisDatabase database,
            ClientConnection client,
            AofManager aofManager,
            PubSubManager pubSubManager,
            RedisConfig redisConfig,
            boolean persist
    ) {
        this.database = database;
        this.client = client;
        this.aofManager = aofManager;
        this.pubSubManager = pubSubManager;
        this.redisConfig = redisConfig;
        this.persist = persist;
    }

    public RedisDatabase database() {
        return database;
    }

    public ClientConnection client() {
        return client;
    }

    public AofManager aofManager() {
        return aofManager;
    }

    public PubSubManager pubSubManager() {
        return pubSubManager;
    }

    public RedisConfig redisConfig() {
        return redisConfig;
    }

    public boolean persist() {
        return persist;
    }
}
