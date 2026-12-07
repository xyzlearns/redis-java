package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class SetCommand implements Command {

    private final RespSerializer serializer = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context)
            throws IOException {

        if (args.size() != 3 && args.size() != 5) {
            return serializer.error("ERR wrong number of arguments");
        }

        String key = args.get(1);
        String value = args.get(2);

        long expiryTime = -1;

        if (args.size() == 5) {
            String expiryType = args.get(3).toLowerCase(Locale.ROOT);

            try {
                long expiry = Long.parseLong(args.get(4));

                if (expiry <= 0) {
                    return serializer.error("ERR invalid expire time");
                }

                if (expiryType.equals("px")) {
                    expiryTime = System.currentTimeMillis() + expiry;
                } else if (expiryType.equals("ex")) {
                    expiryTime = System.currentTimeMillis() + expiry * 1000;
                } else {
                    return serializer.error("ERR syntax error");
                }

            } catch (NumberFormatException e) {
                return serializer.error("ERR value is not an integer or out of range");
            }
        }

        context.database().set(key, value, expiryTime);

        if (context.persist()) {
            context.aofManager().aofWrite(args);
        }

        return serializer.simpleString("OK");
    }
}