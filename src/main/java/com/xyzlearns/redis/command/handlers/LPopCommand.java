package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.util.List;

public class LPopCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() != 2 && args.size() != 3) {
            return resp.error("wrong number of arguments for 'lpop' command");
        }

        String key = args.get(1);

        if (args.size() == 2) {
            String value = context.database().lpop(key);

            if (value != null && context.persist()) {
                context.aofManager().aofWrite(args);
            }

            return resp.bulkString(value);
        }

        try {
            int count = Integer.parseInt(args.get(2));

            if (count < 0) {
                return resp.error("value is out of range");
            }

            List<String> values = context.database().lpop(key, count);

            if (!values.isEmpty() && context.persist()) {
                context.aofManager().aofWrite(args);
            }

            return resp.array(values);

        } catch (NumberFormatException e) {
            return resp.error("value is not an integer or out of range");
        }
    }
}