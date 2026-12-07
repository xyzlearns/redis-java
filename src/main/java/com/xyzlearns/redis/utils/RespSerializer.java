
package com.xyzlearns.redis.utils;

import java.nio.charset.StandardCharsets;
import java.util.List;

public class RespSerializer {

    public String serialize(List<String> command) {
        StringBuilder resp = new StringBuilder();

        resp.append("*").append(command.size()).append("\r\n");

        for (String arg : command) {
            resp.append("$")
                    .append(arg.getBytes(StandardCharsets.UTF_8).length)
                    .append("\r\n")
                    .append(arg)
                    .append("\r\n");
        }

        return resp.toString();
    }

    public String simpleString(String value) {
        return "+" + value + "\r\n";
    }

    public String error(String value) {
        return "-" + value + "\r\n";
    }

    public String integer(long value) {
        return ":" + value + "\r\n";
    }

    public String bulkString(String value) {
        if (value == null) {
            return "$-1\r\n";
        }

        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);

        return "$" + bytes.length + "\r\n"
                + value + "\r\n";
    }

    public String array(List<String> values) {
        StringBuilder response = new StringBuilder();

        response.append("*").append(values.size()).append("\r\n");

        for (String value : values) {
            response.append(bulkString(value));
        }

        return response.toString();
    }
}
