package org.example.gray.graydemo.controller;

import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.common.Result;
import org.example.gray.graydemo.controller.dto.AppConfigRequest;
import org.example.gray.graydemo.controller.dto.AppConfigResponse;
import org.example.gray.graydemo.service.ConfigService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/config")
public class ConfigController {

    private final ConfigService configService;

    /**
     * 获取应用配置（灰度判定）
     *
     * 调用方式：
     *  POST /config/get
     *
     * 请求体：
     * {
     *   "projectCode": "license-center",
     *   "version": "v5.8.0",   // 用于校验客户端缓存版本
     *   "userId": "10002333"
     *   "clientHash": "abcde12345"  // 客户端上次计算的 hash
     * }
     *
     * 返回值：
     *  当前项目的灰度配置判断结果（是否命中灰度）
     */
    @PostMapping("/get")
    public Result<AppConfigResponse> getAppConfig(@RequestBody AppConfigRequest req) {
        if (req.getProjectCode() == null || req.getUserId() == null || req.getVersion() == null) {
            return Result.fail("projectCode、version、userId 不能为空");
        }
        AppConfigResponse response = configService.getAppConfig(req);
        return Result.ok(response);
    }
}
