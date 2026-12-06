
package com.xyzlearns.redis.storage;

import com.xyzlearns.redis.entity.RedisEntry;
import com.xyzlearns.redis.handlers.ClientHandler;

import java.io.IOException;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class RedisStore {

    private final Map<String, RedisEntry> map = new ConcurrentHashMap<>();
    private final Map<String, Deque<String>> listMap = new ConcurrentHashMap<>();
    private final Map<ClientHandler, Set<String>> subscribedChannels = new ConcurrentHashMap<>();

    private final Object listLock = new Object();

    private final Map<String, Deque<Waiter>> waitingClients = new HashMap<>();

    private static class Waiter {
        private final CountDownLatch latch = new CountDownLatch(1);
        private String value;
    }

    public void set(String key, String value, long expiryTime) {
        RedisEntry redisEntry = new RedisEntry(value, expiryTime);
        map.put(key, redisEntry);
    }

    public RedisEntry get(String key) {
        RedisEntry entry = map.get(key);

        if (entry == null) return null;

        if (entry.isExpired()) {
            map.remove(key, entry);
            return null;
        }

        return entry;
    }

    public int rpush(String key, List<String> elements) {
        synchronized (listLock) {

            Deque<String> list = listMap.computeIfAbsent(key, k -> new ArrayDeque<>());

            list.addAll(elements);

            int size = list.size();

            notifyBlockedClients(key, list);

            return size;
        }
    }

    public int lpush(String key, List<String> elements) {
        synchronized (listLock) {

            Deque<String> list = listMap.computeIfAbsent(key, k -> new ArrayDeque<>());

            for (String element : elements) {
                list.addFirst(element);
            }

            int size = list.size();

            notifyBlockedClients(key, list);

            return size;
        }
    }

    private void notifyBlockedClients(String key, Deque<String> list) {

        Deque<Waiter> queue = waitingClients.get(key);

        if (queue == null) return;

        while (!queue.isEmpty() && !list.isEmpty()) {

            Waiter waiter = queue.removeFirst();

            waiter.value = list.removeFirst();

            waiter.latch.countDown();
        }

        if (queue.isEmpty()) {
            waitingClients.remove(key);
        }

        if (list.isEmpty()) {
            listMap.remove(key, list);
        }
    }

    public List<String> getList(String key, int left, int right) {
        synchronized (listLock) {

            Deque<String> list = listMap.get(key);

            if (list == null) return new ArrayList<>();

            List<String> result = new ArrayList<>(list);
            int size = result.size();

            if (left < 0) left = size + left;
            if (right < 0) right = size + right;

            left = Math.max(0, left);
            right = Math.min(size - 1, right);

            if (left > right || left >= size) {
                return new ArrayList<>();
            }

            return new ArrayList<>(result.subList(left, right + 1));
        }
    }

    public int llen(String key) {
        synchronized (listLock) {
            Deque<String> list = listMap.get(key);
            return list == null ? 0 : list.size();
        }
    }

    public String lpop(String key) {
        synchronized (listLock) {
            Deque<String> list = listMap.get(key);

            if (list == null || list.isEmpty()) return null;

            String element = list.removeFirst();

            if (list.isEmpty()) {
                listMap.remove(key, list);
            }

            return element;
        }
    }

    public List<String> lpop(String key, int count) {
        synchronized (listLock) {
            Deque<String> list = listMap.get(key);

            List<String> result = new ArrayList<>();

            if (list == null || list.isEmpty()) return result;

            while (count > 0 && !list.isEmpty()) {
                result.add(list.removeFirst());
                count--;
            }

            if (list.isEmpty()) {
                listMap.remove(key, list);
            }

            return result;
        }
    }

    public String blpop(String key, double timeout) throws InterruptedException {

        Waiter waiter = new Waiter();

        synchronized (listLock) {

            Deque<String> list = listMap.get(key);

            // Check if elements already exist.
            if (list != null && !list.isEmpty()) {
                String element = list.removeFirst();

                if (list.isEmpty()) {
                    listMap.remove(key, list);
                }

                return element;
            }

            // Register this client.
            waitingClients
                    .computeIfAbsent(key, k -> new ArrayDeque<>())
                    .addLast(waiter);
        }

        boolean received;

        try {
            if (timeout == 0) {
                waiter.latch.await();
                received = true;
            } else {
                long timeoutNanos = (long) (timeout * 1_000_000_000L);

                received = waiter.latch.await(timeoutNanos, TimeUnit.NANOSECONDS);
            }
        } catch (InterruptedException e) {

            synchronized (listLock) {
                Deque<Waiter> queue = waitingClients.get(key);

                if (queue != null) {
                    queue.remove(waiter);

                    if (queue.isEmpty()) {
                        waitingClients.remove(key);
                    }
                }
            }

            throw e;
        }

        if (!received) {
            synchronized (listLock) {
                Deque<Waiter> queue = waitingClients.get(key);

                if (queue != null) {
                    queue.remove(waiter);

                    if (queue.isEmpty()) {
                        waitingClients.remove(key);
                    }
                }
            }

            return null;
        }

        return waiter.value;
    }

    public int subscribe(String channel, ClientHandler clientHandler) {

        Set<String> channels = subscribedChannels.computeIfAbsent(
                clientHandler,
                k -> ConcurrentHashMap.newKeySet()
        );

        channels.add(channel);

        return channels.size();
    }

    public int publish(String channel, String message) {

        int count = 0;

        for (Map.Entry<ClientHandler, Set<String>> entry : subscribedChannels.entrySet()) {

            ClientHandler client = entry.getKey();

            if (entry.getValue().contains(channel)) {

                count++;

                try {
                    client.sendPubSubMessage(channel, message);
                } catch (IOException e) {
                    System.err.println("Failed to deliver Pub/Sub message: " + e.getMessage());
                }
            }
        }

        return count;
    }

    public int unsubscribe(String channel, ClientHandler clientHandler) {

        Set<String> channels = subscribedChannels.get(clientHandler);

        if (channels == null) {
            return 0;
        }

        channels.remove(channel);

        int remaining = channels.size();

        if (channels.isEmpty()) {
            subscribedChannels.remove(clientHandler, channels);
        }

        return remaining;
    }

    public Set<String> getSubscribedChannels(ClientHandler clientHandler) {

        Set<String> channels = subscribedChannels.get(clientHandler);

        if (channels == null) {
            return Collections.emptySet();
        }

        return new HashSet<>(channels);
    }
}
