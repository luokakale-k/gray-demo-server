package org.example.gray.graydemo.controller;

import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.common.Result;
import org.example.gray.graydemo.entity.GrayStrategyLog;
import org.example.gray.graydemo.service.GrayStrategyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 灰度策略控制器
 */
@RestController
@RequestMapping("/strategy")
@RequiredArgsConstructor
public class GrayStrategyController {

    private final GrayStrategyService grayStrategyService;

    /**
     * 提交灰度配置（等待审批）
     */
    @PostMapping("/submit")
    public Result<String> submit(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "X-User", defaultValue = "system") String operator) {
        try {
            grayStrategyService.submitGrayStrategy(payload, operator);
            return Result.ok("灰度配置提交成功，等待审批");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("提交灰度配置失败：" + e.getMessage());
        }
    }

    /**
     * 获取灰度审批列表
     * @param projectCode 可选过滤参数
     * @param status 可选状态筛选（pending / approved / rejected）
     */
    @GetMapping("/approvals")
    public Result<Object> listApprovals(
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String status
    ) {
        try {
            Object result = grayStrategyService.listApprovals(projectCode, status);
            return Result.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("获取灰度审批列表失败：" + e.getMessage());
        }
    }


    /**
     * 审批灰度配置接口
     */
    @PostMapping("/approve")
    public Result<String> approveStrategy(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "X-User", required = false) String operator) {
        try {
            grayStrategyService.approveGrayStrategy(payload, operator);
            return Result.ok("审批操作完成");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("审批失败：" + e.getMessage());
        }
    }


    @GetMapping("/logs")
    public Result<List<Map<String, Object>>> listLogs(
            @RequestParam(required = false) String projectCode,
            @RequestParam String targetVersion
    ) {
        List<Map<String, Object>> logs = grayStrategyService.listGrayStrategyLogs(projectCode, targetVersion);
        return Result.ok(logs);
    }

}
