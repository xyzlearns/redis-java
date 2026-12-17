package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.util.List;

public class SetCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() != 3 && args.size() != 5) {
            return resp.error("wrong number of arguments for 'set' command");
        }

        long expiryTime = -1;

        if (args.size() == 5) {
            String expiryType = args.get(3).toUpperCase();

            try {
                long duration = Long.parseLong(args.get(4));
                if (duration <= 0) {
                    return resp.error("invalid expire time in 'set' command");
                }

                switch (expiryType) {
                    case "PX" -> expiryTime = System.currentTimeMillis() + duration;
                    case "EX" -> expiryTime = System.currentTimeMillis() + duration * 1000;
                    default -> {
                        return resp.error("syntax error");
                    }
                }
            } catch (NumberFormatException e) {
                return resp.error("value is not an integer or out of range");
            }
        }

        context.database().set(args.get(1), args.get(2), expiryTime);

        if (context.persist()) {
            context.aofManager().aofWrite(args);
        }

        return resp.simpleString("OK");
    }
}