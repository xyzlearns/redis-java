package com.xyzlearns.redis.command;

import com.xyzlearns.redis.command.handlers.*;
import com.xyzlearns.redis.config.RedisConfig;
import com.xyzlearns.redis.server.ClientConnection;
import com.xyzlearns.redis.storage.RedisDatabase;
import com.xyzlearns.redis.persistence.aof.AofManager;
import com.xyzlearns.redis.pubsub.PubSubManager;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CommandDispatcher {

    private final Map<String, Command> commands = new HashMap<>();
    private final RedisDatabase database;
    private final AofManager aofManager;
    private final PubSubManager pubSubManager;
    private final RedisConfig redisConfig;

    public CommandDispatcher(
            RedisDatabase database,
            AofManager aofManager,
            PubSubManager pubSubManager,
            RedisConfig redisConfig
    ) {
        this.database = database;
        this.aofManager = aofManager;
        this.pubSubManager = pubSubManager;
        this.redisConfig = redisConfig;

        registerCommands();
    }

    private void registerCommands() {
        commands.put("PING", new PingCommand());
        commands.put("ECHO", new EchoCommand());
        commands.put("SET", new SetCommand());
        commands.put("GET", new GetCommand());
    }

    public void execute(List<String> args, OutputStream out, ClientConnection client, boolean persist) throws IOException {

        if (args == null || args.isEmpty()) {
            return;
        }

        String commandName = args.get(0).toUpperCase(Locale.ROOT);

        Command command = commands.get(commandName);

        if (command == null) {
            writeError(out, "ERR unknown command '" + args.get(0) + "'");
            return;
        }

        CommandContext context = new CommandContext(
                database,
                client,
                aofManager,
                pubSubManager,
                redisConfig,
                persist
        );

        String response = command.execute(args, context);

        if (response != null) {
            out.write(response.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    private void writeError(OutputStream out, String message) throws IOException {
        out.write(("-" + message + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}