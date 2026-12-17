package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;
import java.io.IOException;
import java.util.List;

public class MultiCommand implements Command {
    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {
        RespSerializer serializer = new RespSerializer();
        context.client().enterMultiMode();
        return serializer.simpleString("OK");
    }
}
