package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.util.List;

public class DiscardCommand implements Command {
    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {

        RespSerializer respSerializer = new RespSerializer();
        if (!context.client().isMultiMode()){
            return respSerializer.error("DISCARD without MULTI");
        }

        context.client().clearTransactionQueue();
        context.client().exitMultiMode();

        return respSerializer.simpleString("OK");

    }
}
