package org.example.gray.graydemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.gray.graydemo.common.GrayRedisKeys;
import org.example.gray.graydemo.common.Result;
import org.example.gray.graydemo.mapper.SysUserMapper;
import org.example.gray.graydemo.model.SysUser;
import org.example.gray.graydemo.util.JwtUtil;
import org.example.gray.graydemo.util.RedisUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final RedisUtils redisUtils;

    @Resource
    private JwtUtil jwtUtil;

    public Result<?> login(String username, String password) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
                        .last("LIMIT 1")
        );

        if (user == null) {
            return Result.fail("用户不存在");
        }

        /*if (!password.equals(user.getPassword())) {
            return Result.fail("密码错误");
        }*/

        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.fail("该账号已被禁用");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("fromSSO", false);

        String token = jwtUtil.generateToken(claims);

        // 存入 Redis，方便后续登出清除
        String loginKey = GrayRedisKeys.userLogin(user.getId());
        redisUtils.set(loginKey, token, TimeUnit.DAYS.toSeconds(7));

        user.setPassword(null);
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", user);

        return Result.ok(result);
    }

    public Result<?> logout(Long userId) {
        String loginKey = GrayRedisKeys.userLogin(userId);
        redisUtils.del(loginKey);
        return Result.ok("退出成功");
    }
}
