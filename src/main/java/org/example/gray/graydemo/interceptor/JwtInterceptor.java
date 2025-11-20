package org.example.gray.graydemo.interceptor;

import io.jsonwebtoken.Claims;
import org.example.gray.graydemo.common.GrayRedisKeys;
import org.example.gray.graydemo.common.ResponseUtil;
import org.example.gray.graydemo.common.Result;
import org.example.gray.graydemo.util.JwtUtil;
import org.example.gray.graydemo.util.RedisUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final RedisUtils redisUtils;

    public JwtInterceptor(JwtUtil jwtUtil, RedisUtils redisUtils) {
        this.jwtUtil = jwtUtil;
        this.redisUtils = redisUtils;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler)
            throws Exception {

        String token = req.getHeader("Authorization");

        if (token == null || token.isEmpty()) {
            ResponseUtil.writeJson(resp, Result.fail(401, "缺少 Token"));
            return false;
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            Object userIdObj = claims.get("userId");
            Long userId = Long.valueOf(String.valueOf(userIdObj));

            Boolean fromSSO = claims.get("fromSSO", Boolean.class);
            if (Boolean.TRUE.equals(fromSSO)) {
                String logoutKey = GrayRedisKeys.userLogout(userId);
                if (redisUtils.hasKey(logoutKey)) {
                    ResponseUtil.writeJson(resp, Result.fail(401, "登录已过期，请重新登录"));
                    return false;
                }
            }
            req.setAttribute("userId", userId);
        } catch (Exception e) {
            ResponseUtil.writeJson(resp, Result.fail(401, "Token 无效或已过期"));
            return false;
        }

        return true;
    }
}
