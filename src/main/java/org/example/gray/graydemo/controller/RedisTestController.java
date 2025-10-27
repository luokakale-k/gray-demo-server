package org.example.gray.graydemo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/redis/test")
@RequiredArgsConstructor
public class RedisTestController {

    private final StringRedisTemplate redisTemplate;

    @GetMapping("/ping")
    public String ping() {
        redisTemplate.opsForValue().set("gray:test", "ok");
        return redisTemplate.opsForValue().get("gray:test");
    }
}
