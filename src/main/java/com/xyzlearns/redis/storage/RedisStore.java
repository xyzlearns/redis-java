package com.xyzlearns.redis.storage;

import com.xyzlearns.redis.entity.RedisEntry;

import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class RedisStore {
    private final Map<String, RedisEntry> map = new ConcurrentHashMap<>();
    private final Map<String, Deque<String>> listMap = new ConcurrentHashMap<>();
    private CountDownLatch latch = new CountDownLatch(1);

    public void set(String key,String value ,long expiryTime){
        RedisEntry redisEntry = new RedisEntry(value,expiryTime);
        map.put(key,redisEntry);
    }

    public RedisEntry get(String key){
        RedisEntry entry = map.get(key);

        if (entry == null) {
            return null;
        }

        if (entry.isExpired()) {
            map.remove(key, entry);
            return null;
        }

        return entry;
    }

    public int rpush(String key, List<String> elements) {
        listMap.putIfAbsent(key, new ArrayDeque<>());

        Deque<String> list = listMap.get(key);
        list.addAll(elements);

        long count = latch.getCount();

        if (count == 1) latch.countDown();
        return list.size();
    }

    public List<String> getList(String key, int left, int right) {

        Deque<String> list = listMap.get(key);

        if (list == null) {
            return new ArrayList<>();
        }

        List<String> result = new ArrayList<>(list);
        int size = result.size();

        if (left < 0) left = size + left;
        if (right < 0) right = size + right;

        left = Math.max(0, left);
        right = Math.min(size - 1, right);

        if (left > right || left >= size) {
            return new ArrayList<>();
        }

        return result.subList(left, right + 1);
    }

    public int lpush(String key, List<String> elements) {
        listMap.putIfAbsent(key, new ArrayDeque<>());

        Deque<String> list = listMap.get(key);

        for (String element : elements) {
            list.addFirst(element);
        }

        long count = latch.getCount();

        if (count == 1) latch.countDown();

        return list.size();
    }

    public int llen(String key){
        if (listMap.get(key)==null) return 0;
        return listMap.get(key).size();
    }

    public String lpop(String key) {
        Deque<String> list = listMap.get(key);

        if (list == null || list.isEmpty()) {
            return null;
        }

        String element = list.removeFirst();

        if (list.isEmpty()) {
            listMap.remove(key, list);
        }

        return element;
    }

    public List<String> lpop(String key, int count) {
        Deque<String> list = listMap.get(key);

        List<String> result = new ArrayList<>();

        if (list == null || list.isEmpty()) {
            return result;
        }

        while (count > 0 && !list.isEmpty()) {
            result.add(list.removeFirst());
            count--;
        }

        if (list.isEmpty()) {
            listMap.remove(key, list);
        }

        return result;
    }

    public String blpop(String key,long timeOutVal){
        Deque<String> list = listMap.get(key);

        if (list !=null && !list.isEmpty()){
            String element = list.removeFirst();
            return element;
        }

        try {
            if (timeOutVal ==0) latch.await();
            else {
                latch.await(timeOutVal, TimeUnit.SECONDS);
                if (list !=null && !list.isEmpty()){
                    String element = list.removeFirst();
                    return element;
                }
            }

        } catch (InterruptedException e) {
            if (list !=null && !list.isEmpty()){
                String element = list.removeFirst();
                return element;
            }
        }
        return "";
    }
}
