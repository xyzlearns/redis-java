package com.xyzlearns.redis.command;

import com.xyzlearns.redis.command.handlers.*;
import com.xyzlearns.redis.config.RedisConfig;
import com.xyzlearns.redis.persistence.aof.AofManager;
import com.xyzlearns.redis.pubsub.PubSubManager;
import com.xyzlearns.redis.server.ClientConnection;
import com.xyzlearns.redis.storage.RedisDatabase;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CommandDispatcher {

    private final RedisDatabase database;
    private final AofManager aofManager;
    private final PubSubManager pubSubManager;
    private final RedisConfig redisConfig;

    private final Map<String, Command> commands = new HashMap<>();
    private final RespSerializer resp = new RespSerializer();

    private static final Set<String> SUBSCRIBED_ALLOWED = Set.of(
            "SUBSCRIBE",
            "UNSUBSCRIBE",
            "PSUBSCRIBE",
            "PUNSUBSCRIBE",
            "PING",
            "QUIT"
    );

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

        commands.put("RPUSH", new RPushCommand());
        commands.put("LPUSH", new LPushCommand());
        commands.put("LLEN", new LLenCommand());
        commands.put("LRANGE", new LRangeCommand());
        commands.put("LPOP", new LPopCommand());
        commands.put("BLPOP", new BLPopCommand());

        commands.put("SUBSCRIBE", new SubscribeCommand());
        commands.put("UNSUBSCRIBE", new UnsubscribeCommand());
        commands.put("PUBLISH", new PublishCommand());

        commands.put("INCR",new IncrCommand());
        commands.put("MULTI",new MultiCommand());
        commands.put("DISCARD",new DiscardCommand());

        commands.put("CONFIG", new ConfigCommand());
    }


    public void execute(
            List<String> args,
            OutputStream outputStream,
            ClientConnection client,
            boolean persist
    ) throws IOException {

        if (args == null || args.isEmpty()) {
            return;
        }

        String commandName = args.get(0).toUpperCase();

        if (commandName.equals("EXEC")) {

            if (!client.isMultiMode()) {
                write(outputStream, resp.error("EXEC without MULTI"));
                return;
            }

            List<List<String>> queue = client.getTransactionQueue();

            // Exit transaction mode before executing commands
            client.exitMultiMode();
            client.clearTransactionQueue();

            StringBuilder response = new StringBuilder();
            response.append("*").append(queue.size()).append("\r\n");

            CommandContext context = new CommandContext(
                    database,
                    client,
                    aofManager,
                    pubSubManager,
                    redisConfig,
                    persist
            );

            for (List<String> queuedArgs : queue) {

                String queuedCommandName = queuedArgs.get(0).toUpperCase();

                Command queuedCommand = commands.get(queuedCommandName);

                if (queuedCommand == null) {
                    response.append(resp.error("unknown command '" + queuedArgs.get(0) + "'"));
                    continue;
                }

                // Execute directly, bypassing transaction interception
                String result = queuedCommand.execute(queuedArgs, context);

                response.append(result);
            }

            write(outputStream, response.toString());
            return;
        }

        if (client != null && client.isSubscribedMode()
                && !SUBSCRIBED_ALLOWED.contains(commandName)) {

            write(outputStream, resp.error(
                    "Can't execute '" + commandName
                            + "': only (P|S)SUBSCRIBE, "
                            + "(P|S)UNSUBSCRIBE, PING, QUIT allowed"
            ));
            return;
        }

        Command command = commands.get(commandName);

        if (command == null) {
            write(outputStream, resp.error(
                    "unknown command '" + args.get(0) + "'"
            ));
            return;
        }

        // Queue commands during MULTI
        if (client != null && client.isMultiMode() && !commandName.equals("MULTI") && !commandName.equals("DISCARD")) {

            client.queueCommand(args);
            write(outputStream, resp.simpleString("QUEUED"));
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
        write(outputStream, response);
    }


    private void write(OutputStream outputStream, String response)
            throws IOException {

        if (outputStream == null) return;

        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
    }
}