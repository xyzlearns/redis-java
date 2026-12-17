package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;
import java.util.Set;

public class UnsubscribeCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (context.client() == null) {
            return resp.error("client connection required");
        }

        Set<String> channels = context.pubSubManager()
                .getSubscribedChannels(context.client());

        if (args.size() == 1) {
            if (channels.isEmpty()) {
                context.client().exitSubscribedMode();
                return "*3\r\n"
                        + resp.bulkString("unsubscribe")
                        + resp.bulkString("")
                        + resp.integer(0);
            }

            StringBuilder response = new StringBuilder();

            for (String channel : channels) {
                int count = context.pubSubManager().unsubscribe(
                        channel, context.client()
                );

                response.append("*3\r\n")
                        .append(resp.bulkString("unsubscribe"))
                        .append(resp.bulkString(channel))
                        .append(resp.integer(count));
            }

            context.client().exitSubscribedMode();
            return response.toString();
        }

        StringBuilder response = new StringBuilder();

        for (int i = 1; i < args.size(); i++) {
            String channel = args.get(i);

            int count = context.pubSubManager().unsubscribe(
                    channel, context.client()
            );

            response.append("*3\r\n")
                    .append(resp.bulkString("unsubscribe"))
                    .append(resp.bulkString(channel))
                    .append(resp.integer(count));
        }

        if (context.pubSubManager()
                .getSubscribedChannels(context.client()).isEmpty()) {
            context.client().exitSubscribedMode();
        }

        return response.toString();
    }
}