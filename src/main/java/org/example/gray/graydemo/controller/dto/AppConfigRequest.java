package org.example.gray.graydemo.controller.dto;

import lombok.Data;

/**
 * 应用配置接口（/config/get）的请求对象
 *
 * 用途：
 *  - 客户端或前端请求时传入的参数，用于灰度命中判断
 *  - 必传：projectCode、version、userId、clientHash
 */
@Data
public class AppConfigRequest {

    /** 项目唯一标识，例如 "license-center" */
    private String projectCode;

    /** 目标版本号，例如 "v5.8.0"（灰度目标版本） */
    private String version;

    /** 用户唯一标识 */
    private String userId;

    /** 客户端上一次计算的 hash，用于快速一致性校验 */
    private String clientHash;
}
