package com.xyzlearns.redis.command.handlers;

import com.xyzlearns.redis.command.Command;
import com.xyzlearns.redis.command.CommandContext;
import com.xyzlearns.redis.utils.RespSerializer;

import java.io.IOException;
import java.util.List;

public class BLPopCommand implements Command {

    private final RespSerializer resp = new RespSerializer();

    @Override
    public String execute(List<String> args, CommandContext context) throws IOException {
        if (context.client() != null && context.client().isMultiMode()) {
            context.database().queue(args);
            return resp.simpleString("QUEUED");
        }

        if (args.size() != 3) {
            return resp.error("wrong number of arguments for 'blpop' command");
        }

        try {
            double timeout = Double.parseDouble(args.get(2));

            if (timeout < 0 || !Double.isFinite(timeout)) {
                return resp.error("timeout is out of range");
            }

            String key = args.get(1);
            String value = context.database().blpop(key, timeout);

            if (value == null) {
                return "*-1\r\n";
            }

            if (context.persist()) {
                context.aofManager().aofWrite(List.of("LPOP", key));
            }

            return "*2\r\n" + resp.bulkString(key) + resp.bulkString(value);

        } catch (NumberFormatException e) {
            return resp.error("timeout is not a float or out of range");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return resp.error("operation interrupted");
        }
    }
}