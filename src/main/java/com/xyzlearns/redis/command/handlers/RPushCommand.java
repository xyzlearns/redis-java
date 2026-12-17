package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.util.List;

public class RPushCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() < 3) {
            return resp.error("wrong number of arguments for 'rpush' command");
        }

        int size = context.database().rpush(
                args.get(1), args.subList(2, args.size())
        );

        if (context.persist()) context.aofManager().aofWrite(args);

        return resp.integer(size);
    }
}