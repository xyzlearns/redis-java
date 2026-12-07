package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.entity.RedisEntry;
import com.xyzlearns.redis.utils.RespSerializer;

import java.util.List;

public class GetCommand implements Command {

    private final RespSerializer serializer = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) {

        if (args.size() != 2) {
            return serializer.error("ERR wrong number of arguments");
        }

        RedisEntry entry = context.database().get(args.get(1));

        if (entry == null) {
            return "$-1\r\n";
        }

        return serializer.bulkString(entry.getValue());
    }
}