package com.example.foodrecommend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class CacheService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public static final String HOT_RECOMMEND_KEY = "hot_recommend";
    public static final String USER_PROFILE_KEY = "user_profile_";
    public static final String RECOMMEND_USERCF_KEY = "recommend_usercf_";
    public static final String RECOMMEND_ITEMCF_KEY = "recommend_itemcf_";
    public static final String RECOMMEND_PROFILE_KEY = "recommend_profile_";

    public void setCache(String key, Object data, long timeoutMinutes) {
        redisTemplate.opsForValue().set(key, data, timeoutMinutes, TimeUnit.MINUTES);
    }

    public Object getCache(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public void deleteCache(String key) {
        redisTemplate.delete(key);
    }
}