package org.example.gray.graydemo.service;

import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.mapper.GrayWhitelistMapper;
import org.springframework.stereotype.Service;

/**
 * 白名单查询服务
 */
@Service
@RequiredArgsConstructor
public class GrayWhitelistService {

    private final GrayWhitelistMapper grayWhitelistMapper;

    /**
     * 判断用户是否在指定策略的白名单中
     */
    public boolean isUserInWhitelist(String projectCode, Long strategyId, String userId) {
        return grayWhitelistMapper.exists(projectCode, strategyId, userId) > 0;
    }
}
