package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class ConfigCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {

        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() != 3 || !args.get(1).equalsIgnoreCase("GET")) {
            return resp.error("syntax error");
        }

        String parameter = args.get(2).toLowerCase();
        String value = context.redisConfig().getConfig(parameter);

        if (value == null) {
            return "*0\r\n";
        }

        return "*2\r\n"
                + resp.bulkString(parameter)
                + resp.bulkString(value);
    }
}