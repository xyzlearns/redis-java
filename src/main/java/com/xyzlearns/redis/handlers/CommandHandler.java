package com.xyzlearns.redis.handlers;

import com.xyzlearns.redis.aof.AofManager;
import com.xyzlearns.redis.config.RedisConfig;
import com.xyzlearns.redis.entity.RedisEntry;
import com.xyzlearns.redis.storage.RedisStore;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class CommandHandler {
    private final RedisStore store;
    private final RedisConfig redisConfig;
    private final AofManager aofManager;


    public CommandHandler(RedisStore redisStore, RedisConfig redisConfig) {
        this.store = redisStore;
        this.redisConfig = redisConfig;
        this.aofManager = new AofManager(redisConfig);
    }

    private static final Set<String> SUBSCRIBED_ALLOWED_COMMANDS = Set.of(
            "subscribe",
            "unsubscribe",
            "psubscribe",
            "punsubscribe",
            "ping",
            "quit"
    );

    public void execute(List<String> commands, OutputStream out) throws IOException {
        execute(commands, out, null, true);
    }

    public void execute(List<String> commands, OutputStream out, ClientHandler clientHandler) throws IOException {
        execute(commands, out, clientHandler, true);
    }

    // Used for AOF replay, where persistence must be disabled.
    public void execute(List<String> commands, OutputStream out, boolean persist) throws IOException {
        execute(commands, out, null, persist);
    }

    public void execute(List<String> commands, OutputStream out,ClientHandler clientHandler,boolean persist) throws IOException{
        if (commands == null || commands.isEmpty()) {
            return;
        }

        String command = commands.get(0).toLowerCase();

        // Subscribed-mode validation
        if (clientHandler != null && clientHandler.isSubscribedMode() && !SUBSCRIBED_ALLOWED_COMMANDS.contains(command)) {

            out.write(("-ERR Can't execute '" + command + "' in subscribed mode\r\n").getBytes(StandardCharsets.UTF_8));

            out.flush();
            return;
        }

        switch (command) {
            case "ping" -> {
                if (clientHandler != null && clientHandler.isSubscribedMode()) {
                    out.write(("*2\r\n" + "$4\r\npong\r\n" + "$0\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                } else {
                    out.write("+PONG\r\n".getBytes(StandardCharsets.UTF_8));
                }
            }
            case "echo" -> {

                if (commands.size() != 2) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes());
                    return;
                }

                writeBulkString(commands.get(1), out);
            }
            case "set" -> {

                if (commands.size() != 3 && commands.size() != 5) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes());
                    return;
                }

                String key = commands.get(1);
                String value = commands.get(2);

                long expiryTime = -1;

                if (commands.size() == 5) {

                    String expiryType = commands.get(3).toLowerCase();
                    long expiry = Long.parseLong(commands.get(4));

                    if (expiry <= 0) {
                        out.write("-ERR invalid expire time\r\n".getBytes());
                        return;
                    }

                    if (expiryType.equals("px")) {
                        expiryTime = System.currentTimeMillis() + expiry;

                    } else if (expiryType.equals("ex")) {
                        expiryTime = System.currentTimeMillis() + expiry * 1000;

                    } else {
                        out.write("-ERR syntax error\r\n".getBytes());
                        return;
                    }
                }

                store.set(key, value, expiryTime);

                if (persist) {
                    aofManager.aofWrite(commands);
                }

                out.write("+OK\r\n".getBytes());
            }
            case "get" -> {

                if (commands.size() != 2) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes());
                    return;
                }

                RedisEntry entry = store.get(commands.get(1));

                if (entry == null) {
                    out.write("$-1\r\n".getBytes());
                } else {
                    writeBulkString(entry.getValue(), out);
                }
            }
            case "rpush" -> {
                if (commands.size() < 3) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes());
                    return;
                }

                String key = commands.get(1);

                int size = store.rpush(key, commands.subList(2, commands.size()));

                if (persist) {
                    aofManager.aofWrite(commands);
                }

                out.write((":" + size + "\r\n").getBytes(StandardCharsets.UTF_8));
            }
            case "lpush" -> {
                if (commands.size() < 3) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes());
                    return;
                }

                String key = commands.get(1);

                int size = store.lpush(key, commands.subList(2, commands.size()));

                if (persist) {
                    aofManager.aofWrite(commands);
                }

                out.write((":" + size + "\r\n").getBytes(StandardCharsets.UTF_8));
            }
            case "llen" -> {
                String key = commands.get(1);
                int size = store.llen(key);
                out.write((":" + size + "\r\n").getBytes(StandardCharsets.UTF_8));
            }
            case "lrange" -> {
                String listKey = commands.get(1);
                int left = Integer.parseInt(commands.get(2));
                int right = Integer.parseInt(commands.get(3));

                List<String> list = store.getList(listKey, left, right);

                StringBuilder response = new StringBuilder();
                response.append("*").append(list.size()).append("\r\n");

                for (String element : list) {
                    response.append("$")
                            .append(element.getBytes(StandardCharsets.UTF_8).length)
                            .append("\r\n")
                            .append(element)
                            .append("\r\n");
                }

                out.write(response.toString().getBytes(StandardCharsets.UTF_8));
            }
            case "lpop" -> {
                String key = commands.get(1);

                if (commands.size() == 2) {
                    String element = store.lpop(key);

                    if (element == null) {
                        out.write("$-1\r\n".getBytes(StandardCharsets.UTF_8));
                    } else {
                        if (persist) {
                            aofManager.aofWrite(commands);
                        }

                        writeBulkString(element, out);
                    }
                }
                else {
                    int count = Integer.parseInt(commands.get(2));

                    List<String> elements = store.lpop(key, count);

                    if (persist && !elements.isEmpty()) {
                        aofManager.aofWrite(commands);
                    }

                    out.write(("*" + elements.size() + "\r\n").getBytes(StandardCharsets.UTF_8));

                    for (String element : elements) {
                        writeBulkString(element, out);
                    }
                }
            }
            case "blpop" -> {
                String key = commands.get(1);
                double timeout = Double.parseDouble(commands.get(2));

                try {
                    String element = store.blpop(key, timeout);

                    if (element != null && persist) {
                        aofManager.aofWrite(List.of("LPOP", key));
                    }

                    if (element == null) {
                        out.write("*-1\r\n".getBytes(StandardCharsets.UTF_8));
                    } else {
                        out.write("*2\r\n".getBytes(StandardCharsets.UTF_8));

                        for (String value : List.of(key, element)) {
                            byte[] bytes = value.getBytes(StandardCharsets.UTF_8);

                            out.write(("$" + bytes.length + "\r\n")
                                    .getBytes(StandardCharsets.UTF_8));
                            out.write(bytes);
                            out.write("\r\n".getBytes(StandardCharsets.UTF_8));
                        }
                    }

                    out.flush();

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }

            case "subscribe" -> {

                if (commands.size() < 2) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes(StandardCharsets.UTF_8));
                    return;
                }

                if (clientHandler == null) {
                    out.write("-ERR client context missing\r\n".getBytes(StandardCharsets.UTF_8));
                    return;
                }

                String channel = commands.get(1);

                int size = store.subscribe(channel, clientHandler);

                clientHandler.enterSubscribedMode();

                String response = "*3\r\n" +
                                "$9\r\nsubscribe\r\n" +
                                "$" + channel.getBytes(StandardCharsets.UTF_8).length + "\r\n" +
                                channel + "\r\n" +
                                ":" + size + "\r\n";

                out.write(response.getBytes(StandardCharsets.UTF_8));
            }

            case "publish" -> {

                if (commands.size() != 3) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes(StandardCharsets.UTF_8));
                    return;
                }

                String channel = commands.get(1);
                String message = commands.get(2);

                int count = store.publish(channel, message);

                out.write((":" + count + "\r\n").getBytes(StandardCharsets.UTF_8));
            }

            case "unsubscribe" -> {

                if (clientHandler == null) {
                    out.write("-ERR client context missing\r\n".getBytes(StandardCharsets.UTF_8));
                    return;
                }

                // Redis UNSUBSCRIBE without arguments unsubscribes from all channels.
                Set<String> channels;

                if (commands.size() == 1) {
                    channels = new HashSet<>(store.getSubscribedChannels(clientHandler));

                    if (channels.isEmpty()) {
                        channels.add("");
                    }

                } else {
                    channels = new LinkedHashSet<>(commands.subList(1, commands.size()));
                }

                for (String channel : channels) {

                    int remaining = store.unsubscribe(channel, clientHandler);

                    String response = "*3\r\n" +
                            "$11\r\nunsubscribe\r\n" +
                            "$" + channel.getBytes(StandardCharsets.UTF_8).length + "\r\n" +
                            channel + "\r\n" +
                            ":" + remaining + "\r\n";

                    out.write(response.getBytes(StandardCharsets.UTF_8));
                }

                if (store.getSubscribedChannels(clientHandler).isEmpty()) {
                    clientHandler.exitSubscribedMode();
                }
            }

            case "config" -> {
                if (commands.size() != 3 ||
                        !commands.get(1).equalsIgnoreCase("get")) {
                    out.write("-ERR wrong number of arguments\r\n".getBytes());
                    return;
                }

                config(commands.get(2), out);

            }
            default -> out.write(("-ERR unknown command '" + commands.get(0) + "'\r\n").getBytes());
        }

        out.flush();
    }

    private void writeBulkString(String value, OutputStream out)
            throws IOException {

        byte[] data = value.getBytes();

        out.write(("$" + data.length + "\r\n").getBytes());
        out.write(data);
        out.write("\r\n".getBytes());
    }

    private void config(String parameter, OutputStream out) throws IOException {

        String value = redisConfig.getConfig(parameter);

        if (value == null) {
            out.write("*0\r\n".getBytes());
            return;
        }

        out.write("*2\r\n".getBytes());
        writeBulkString(parameter, out);
        writeBulkString(value, out);
    }
}

