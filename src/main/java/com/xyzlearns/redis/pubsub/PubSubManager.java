
package com.xyzlearns.redis.pubsub;

import com.xyzlearns.redis.server.ClientConnection;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PubSubManager {

    private final Map<ClientConnection, Set<String>> subscribedChannels = new ConcurrentHashMap<>();

    public int subscribe(String channel, ClientConnection client) {

        Set<String> channels = subscribedChannels.computeIfAbsent(
                client,
                key -> ConcurrentHashMap.newKeySet()
        );

        channels.add(channel);
        return channels.size();
    }

    public int unsubscribe(String channel, ClientConnection client) {

        Set<String> channels = subscribedChannels.get(client);

        if (channels == null) {
            return 0;
        }

        channels.remove(channel);

        int remaining = channels.size();

        if (channels.isEmpty()) {
            subscribedChannels.remove(client, channels);
        }

        return remaining;
    }

    public int publish(String channel, String message) {

        int count = 0;

        for (Map.Entry<ClientConnection, Set<String>> entry : subscribedChannels.entrySet()) {

            ClientConnection client = entry.getKey();

            if (entry.getValue().contains(channel)) {
                try {
                    client.sendPubSubMessage(channel, message);
                    count++;
                } catch (IOException e) {
                    System.err.println("Pub/Sub delivery failed: " + e.getMessage());
                }
            }
        }

        return count;
    }

    public Set<String> getSubscribedChannels(ClientConnection client) {

        Set<String> channels = subscribedChannels.get(client);

        if (channels == null) {
            return Collections.emptySet();
        }

        return new HashSet<>(channels);
    }

    public void removeClient(ClientConnection client) {
        subscribedChannels.remove(client);
    }
}
