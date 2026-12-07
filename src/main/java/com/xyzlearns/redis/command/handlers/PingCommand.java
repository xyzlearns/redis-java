package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class PingCommand implements Command {

    private final RespSerializer serializer = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {
        if (args.size() > 2) {
            return serializer.error("ERR wrong number of arguments for 'ping' command");
        }

        return args.size() == 2 ? serializer.bulkString(args.get(1)) : serializer.simpleString("PONG");
    }
}