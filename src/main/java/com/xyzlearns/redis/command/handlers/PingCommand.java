package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class PingCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() > 2) {
            return resp.error("wrong number of arguments for 'ping' command");
        }

        if (context.client() != null && context.client().isSubscribedMode()) {
            if (args.size() == 2) {
                return "*2\r\n" + resp.bulkString("pong") + resp.bulkString(args.get(1));
            }
            return "*2\r\n" + resp.bulkString("pong") + resp.bulkString("");
        }

        return args.size() == 1
                ? resp.simpleString("PONG")
                : resp.bulkString(args.get(1));
    }
}