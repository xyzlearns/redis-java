package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class PublishCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() != 3) {
            return resp.error("wrong number of arguments for 'publish' command");
        }

        int subscribers = context.pubSubManager().publish(
                args.get(1), args.get(2)
        );

        return resp.integer(subscribers);
    }
}