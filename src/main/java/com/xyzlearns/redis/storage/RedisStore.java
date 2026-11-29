package com.xyzlearns.redis.storage;

import com.xyzlearns.redis.entity.RedisEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStore {
    private final Map<String, RedisEntry> map = new ConcurrentHashMap<>();
    private final Map<String, List<String>> listMap = new ConcurrentHashMap<>();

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

    public int setListMap(String key, List<String> elements) {
        listMap.putIfAbsent(key, new ArrayList<>());

        List<String> list = listMap.get(key);
        list.addAll(elements);

        return list.size();
    }

    public  List<String> getList(String key, int left, int right){
        List<String> list = listMap.get(key);
        List<String> result = new ArrayList<>();
        for (int i=left;i<=right;i++){
            result.add(list.get(i));
        }
        return result;
    }
}
