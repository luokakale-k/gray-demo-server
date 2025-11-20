package org.example.gray.graydemo.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Redis 通用工具类
 * - 支持任意对象读写（通过 Jackson 序列化）
 * - 封装 get/set/del/exists 操作
 * - 自动 TTL 控制
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisUtils {

    private final RedisTemplate<String, Object> redisTemplate;

    /** 写入对象并设置过期时间（秒） */
    public void set(String key, Object value, long ttlSeconds) {
        try {
            redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
            log.info("[Redis] SET key={} ttl={}s", key, ttlSeconds);
        } catch (Exception e) {
            log.error("[Redis] SET 失败 key={} err={}", key, e.getMessage(), e);
        }
    }

    /** 写入对象（不过期） */
    public void set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            log.info("[Redis] SET(无TTL) key={}", key);
        } catch (Exception e) {
            log.error("[Redis] SET(无TTL) 失败 key={} err={}", key, e.getMessage(), e);
        }
    }

    /** 读取对象 */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> clazz) {
        try {
            Object val = redisTemplate.opsForValue().get(key);
            if (val == null) return null;
            if (clazz.isInstance(val)) {
                return (T) val;
            } else {
                log.warn("[Redis] GET 类型不匹配 key={} 实际类型={}", key, val.getClass().getName());
                return null;
            }
        } catch (Exception e) {
            log.error("[Redis] GET 失败 key={} err={}", key, e.getMessage(), e);
            return null;
        }
    }

    /** 删除 Key */
    public void del(String key) {
        try {
            redisTemplate.delete(key);
            log.info("[Redis] DEL key={}", key);
        } catch (Exception e) {
            log.error("[Redis] DEL 失败 key={} err={}", key, e.getMessage(), e);
        }
    }

    /** 判断 Key 是否存在 */
    public boolean exists(String key) {
        try {
            Boolean exists = redisTemplate.hasKey(key);
            return Boolean.TRUE.equals(exists);
        } catch (Exception e) {
            log.error("[Redis] EXISTS 失败 key={} err={}", key, e.getMessage(), e);
            return false;
        }
    }

    /**
     * 判断 key 是否存在
     */
    public boolean hasKey(String key) {
        try {
            Boolean exist = redisTemplate.hasKey(key);
            return exist != null && exist;
        } catch (Exception e) {
            log.error("[Redis] EXISTS 失败 key={} err={}", key, e.getMessage(), e);
            return false;
        }
    }


    /** 设置过期时间（秒） */
    public void expire(String key, long ttlSeconds) {
        try {
            redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
            log.info("[Redis] EXPIRE key={} ttl={}s", key, ttlSeconds);
        } catch (Exception e) {
            log.error("[Redis] EXPIRE 失败 key={} err={}", key, e.getMessage(), e);
        }
    }
}
