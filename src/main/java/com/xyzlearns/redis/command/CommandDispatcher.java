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
        commands.put("EXEC", new Command() {
            @Override
            public String execute(List<String> args, CommandContext context) throws IOException {
                return "";
            }
        });

        commands.put("CONFIG", new ConfigCommand());
    }

    public void execute(
            List<String> args,
            OutputStream outputStream,
            ClientConnection client,
            boolean persist
    ) throws IOException {

        if (args.get(0).equalsIgnoreCase("EXEC")){
            RespSerializer respSerializer = new RespSerializer();
            if (!client.isMultiMode()) {
                write(outputStream, resp.error("EXEC without MULTI"));

            }else {
                List<List<String>> queue = database.getQueue();
                client.exitMultiMode();
                if(queue.isEmpty()){
                    write(outputStream,"*0\r\n");
                }else {
                    for (List<String> q :queue){
                        execute(q,outputStream,client,persist);
                    }
                }



            }

        }

        if (args == null || args.isEmpty()) {
            return;
        }

        String commandName = args.get(0).toUpperCase();

        if (client != null && client.isSubscribedMode() && !SUBSCRIBED_ALLOWED.contains(commandName)) {
            write(outputStream, resp.error(
                    "Can't execute '" + commandName
                            + "': only (P|S)SUBSCRIBE, "
                            + "(P|S)UNSUBSCRIBE, PING, QUIT allowed"
            ));
            return;
        }

        Command command = commands.get(commandName);

        if (command == null) {
            write(outputStream, resp.error("unknown command '" + args.get(0) + "'"));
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