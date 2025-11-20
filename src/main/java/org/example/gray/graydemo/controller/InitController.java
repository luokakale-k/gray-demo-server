package org.example.gray.graydemo.controller;

import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.common.Result;
import org.example.gray.graydemo.util.RedisUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/gray")
@RequiredArgsConstructor
public class InitController {

    private final RedisUtils redisUtils;

    /**
     * 初始化接口：用于测试 JWT + 单点退出
     */
    @GetMapping("/init")
    public Result<?> init(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        // 模拟返回一些初始化数据
        return Result.ok("欢迎回来，用户ID：" + userId);
    }
}
