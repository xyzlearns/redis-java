package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class SubscribeCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() < 2) {
            return resp.error("wrong number of arguments for 'subscribe' command");
        }

        if (context.client() == null) {
            return resp.error("client connection required");
        }

        context.client().enterSubscribedMode();

        StringBuilder response = new StringBuilder();

        // Preserve the original implementation: subscribe to the first channel.
        String channel = args.get(1);
        int count = context.pubSubManager().subscribe(
                channel, context.client()
        );

        response.append("*3\r\n")
                .append(resp.bulkString("subscribe"))
                .append(resp.bulkString(channel))
                .append(resp.integer(count));

        return response.toString();
    }
}