package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class LRangeCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() != 4) {
            return resp.error("wrong number of arguments for 'lrange' command");
        }

        try {
            int start = Integer.parseInt(args.get(2));
            int stop = Integer.parseInt(args.get(3));

            List<String> result = context.database().getList(
                    args.get(1), start, stop
            );

            return resp.array(result);

        } catch (NumberFormatException e) {
            return resp.error("value is not an integer or out of range");
        }
    }
}