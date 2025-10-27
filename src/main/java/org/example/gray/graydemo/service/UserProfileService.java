package org.example.gray.graydemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.entity.UserProfile;
import org.example.gray.graydemo.mapper.UserProfileMapper;
import org.springframework.stereotype.Service;

/**
 * 用户画像查询服务（为灰度判定提供上下文）
 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserProfileMapper userProfileMapper;

    /**
     * 根据 userId 读取用户画像；若不存在，返回 null
     */
    public UserProfile loadByUserId(String userId) {
        // 若是字符串ID且表里是BIGINT，注意做好转换/兜底
        Long uid;
        try { uid = Long.parseLong(userId); } catch (Exception e) { return null; }

        return userProfileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>()
                        .eq(UserProfile::getUserId, uid)
                        .last("limit 1")
        );
    }
}
