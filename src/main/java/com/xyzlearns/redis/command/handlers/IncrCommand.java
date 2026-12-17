package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.entity.RedisEntry;
import com.xyzlearns.redis.utils.RespSerializer;
import java.io.IOException;
import java.util.List;

public class IncrCommand implements Command {
    private final RespSerializer resp = new RespSerializer();
    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {
        if(context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size()!=2){
            return resp.error("wrong number of arguments for 'INCR' command");
        }
        String key = args.get(1);

        RedisEntry entry = context.database().get(key);
        if (entry == null){
            context.database().set(key,"1",-1);
            return resp.integer(1L);
        }

        boolean valid = isValid(entry.getValue());

        if (!valid){
            return resp.error("value is not an integer or out of range");
        }

        long val = Long.parseLong(entry.getValue());
        val++;
        String value = String.valueOf(val);

        context.database().set(key,value, entry.getExpiryTime());

        return resp.integer(val);
    }

    public static boolean isValid(String str) {
        try {
            Long.parseLong(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
