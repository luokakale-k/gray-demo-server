package org.example.gray.graydemo.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.entity.GrayStrategy;
import org.example.gray.graydemo.entity.GrayStrategyLog;
import org.example.gray.graydemo.mapper.GrayStrategyMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.commons.codec.digest.DigestUtils;
import org.example.gray.graydemo.mapper.GrayStrategyLogMapper;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 灰度策略业务逻辑层
 */
@Service
@RequiredArgsConstructor
public class GrayStrategyService {

    @Resource
    private GrayStrategyMapper grayStrategyMapper;

    @Resource
    private GrayStrategyLogMapper logMapper;

    /**
     * 提交灰度配置
     *
     * @param payload  前端传入的 JSON 对象
     * @param operator 当前操作人
     */
    @Transactional
    public void submitGrayStrategy(Map<String, Object> payload, String operator) {
        String projectCode = (String) payload.get("projectCode");
        String targetVersion = (String) payload.get("targetVersion");

        if (projectCode == null || targetVersion == null) {
            throw new IllegalArgumentException("projectCode 与 targetVersion 不能为空");
        }

        // 判断是否存在审批中的配置
        GrayStrategy pending = grayStrategyMapper.selectOne(
                new LambdaQueryWrapper<GrayStrategy>()
                        .eq(GrayStrategy::getProjectCode, projectCode)
                        .eq(GrayStrategy::getTargetVersion, targetVersion)
                        .eq(GrayStrategy::getApprovalStatus, "pending")
                        .eq(GrayStrategy::getIsDeleted, 0)
                        .last("LIMIT 1")
        );

        if (pending != null) {
            throw new IllegalStateException("当前项目版本已有待审批的灰度配置，请勿重复提交。");
        }

        // 查询同项目+版本记录
        GrayStrategy existing = grayStrategyMapper.selectOne(
                new LambdaQueryWrapper<GrayStrategy>()
                        .eq(GrayStrategy::getProjectCode, projectCode)
                        .eq(GrayStrategy::getTargetVersion, targetVersion)
                        .eq(GrayStrategy::getIsDeleted, 0)
                        .last("LIMIT 1")
        );

        if (existing != null) {
            //自增配置版本
            existing.setConfigVersion(existing.getConfigVersion() + 1);

            // 业务字段更新
            existing.setPercentage((Integer) payload.getOrDefault("percentage", 0));
            existing.setStartAt(parseToLocalDateTime(payload.get("startAt")));
            existing.setEndAt(parseToLocalDateTime(payload.get("endAt")));
            existing.setRemark((String) payload.get("remark"));
            existing.setTypesJson(JSON.toJSONString(payload.get("types")));
            existing.setRulesJson(JSON.toJSONString(payload.get("rules")));
            existing.setCacheTtl(resolveCacheTtlByEnv());

            // 状态重置为待审
            existing.setApprovalStatus("pending");
            existing.setUpdatedBy(operator);
            existing.setUpdatedAt(LocalDateTime.now());

            grayStrategyMapper.updateById(existing);
            return;
        }

        // === 不存在则新建 ===
        // 找该项目+该版本目前最大的 config_version
        Integer maxVersion = grayStrategyMapper.selectMaxConfigVersion(projectCode, targetVersion);
        int newVersion = (maxVersion == null ? 0 : maxVersion) + 1;

        GrayStrategy strategy = new GrayStrategy();
        strategy.setProjectCode(projectCode);
        strategy.setTargetVersion(targetVersion);
        strategy.setConfigVersion(newVersion);

        String etag = "sha1-" + DigestUtils.sha1Hex(
                projectCode + "-" + targetVersion + "-" + System.currentTimeMillis());
        strategy.setEtag(etag);

        strategy.setApprovalStatus("pending");
        strategy.setPercentage((Integer) payload.getOrDefault("percentage", 0));
        strategy.setStartAt(parseToLocalDateTime(payload.get("startAt")));
        strategy.setEndAt(parseToLocalDateTime(payload.get("endAt")));
        strategy.setRemark((String) payload.get("remark"));
        strategy.setTypesJson(JSON.toJSONString(payload.get("types")));
        strategy.setRulesJson(JSON.toJSONString(payload.get("rules")));
        strategy.setCacheTtl((Integer) payload.getOrDefault("cacheTtl", 5));
        strategy.setCreatedBy(operator);
        strategy.setUpdatedBy(operator);

        grayStrategyMapper.insert(strategy);
    }




    // 审批列表接口
    public List<Map<String, Object>> listApprovals(String projectCode, String status) {

        LambdaQueryWrapper<GrayStrategy> wrapper = new LambdaQueryWrapper<>();
        if (projectCode != null && !projectCode.isEmpty()) {
            wrapper.eq(GrayStrategy::getProjectCode, projectCode);
        }
        wrapper.orderByDesc(GrayStrategy::getUpdatedAt);

        List<GrayStrategy> list = grayStrategyMapper.selectList(wrapper);

        // 把 JSON 字段反序列化成对象，返回给前端
        return list.stream().map(item -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", item.getId());
            map.put("projectCode", item.getProjectCode());
            map.put("configVersion", item.getConfigVersion());
            map.put("targetVersion", item.getTargetVersion());
            map.put("approval_status", item.getApprovalStatus());
            map.put("percentage", item.getPercentage());
            map.put("startAt", item.getStartAt());
            map.put("endAt", item.getEndAt());
            map.put("remark", item.getRemark());
            map.put("cacheTtl", item.getCacheTtl());
            map.put("createdBy", item.getCreatedBy());
            map.put("updatedBy", item.getUpdatedBy());
            map.put("updatedAt", item.getUpdatedAt());

            // JSON 字段反序列化
            map.put("types", safeParseList(item.getTypesJson()));
            map.put("rules", safeParseMap(item.getRulesJson()));

            return map;
        }).collect(Collectors.toList());
    }


    /**
     * 灰度配置审批逻辑
     */
    public void approveGrayStrategy(Map<String, Object> payload, String operator) {

        Long strategyId = Long.valueOf(payload.get("id").toString());
        String action = (String) payload.get("action");  // approved / rejected
        String remark = (String) payload.getOrDefault("remark", "");

        GrayStrategy strategy = grayStrategyMapper.selectById(strategyId);
        if (strategy == null) {
            throw new RuntimeException("灰度配置不存在");
        }

        // 审批通过
        if ("approved".equals(action)) {
            strategy.setApprovalStatus("approved");
            strategy.setUpdatedBy(operator);
            grayStrategyMapper.updateById(strategy);

            /// 重新生成 ETag，确保缓存刷新
            String newEtag = "sha1-" + DigestUtils.sha1Hex(
                    strategy.getProjectCode() + "-" +
                            strategy.getTargetVersion() + "-" +
                            System.currentTimeMillis());
            strategy.setEtag(newEtag);

            // 构造日志记录
            GrayStrategyLog log = new GrayStrategyLog();
            log.setStrategyId(strategyId);
            log.setProjectCode(strategy.getProjectCode());
            log.setTargetVersion(strategy.getTargetVersion());
            log.setChangeType("approve");
            log.setVersionBefore(strategy.getConfigVersion() - 1);
            log.setVersionAfter(strategy.getConfigVersion());
            log.setOperator(operator);
            log.setRemark("审批通过：" + remark);

            //当前配置（newConfig）
            log.setNewConfig(buildCleanJsonSnapshot(strategy));

            //获取上一个版本配置，作为 oldConfig
            GrayStrategyLog prevApproved = logMapper.selectOne(
                    new LambdaQueryWrapper<GrayStrategyLog>()
                            .eq(GrayStrategyLog::getProjectCode, strategy.getProjectCode())
                            .eq(GrayStrategyLog::getTargetVersion, strategy.getTargetVersion())
                            .eq(GrayStrategyLog::getChangeType, "approve")
                            .eq(GrayStrategyLog::getVersionAfter, strategy.getConfigVersion() - 1)
                            .orderByDesc(GrayStrategyLog::getId)
                            .last("LIMIT 1")
            );
            if (prevApproved != null && prevApproved.getNewConfig() != null) {
                log.setOldConfig(prevApproved.getNewConfig());
            } else {
                log.setOldConfig("{}");
            }


            //插入日志
            logMapper.insert(log);
        }


        // 审批拒绝
        else if ("rejected".equals(action)) {
            strategy.setApprovalStatus("rejected");
            strategy.setUpdatedBy(operator);
            grayStrategyMapper.updateById(strategy);
            //不写入 gray_strategy_log
        }

        else {
            throw new IllegalArgumentException("无效的审批动作: " + action);
        }
    }


    /**
     * 查询灰度配置的变更链路日志
     *
     * @param projectCode   项目标识（可选）
     * @param targetVersion 目标版本号（必填）
     * @return 灰度变更链路列表（按时间倒序）
     */
    public List<Map<String, Object>> listGrayStrategyLogs(String projectCode, String targetVersion) {

        if (targetVersion == null || targetVersion.trim().isEmpty()) {
            throw new IllegalArgumentException("targetVersion 参数不能为空");
        }

        // 查询 gray_strategy_log 表中符合条件的日志记录
        List<GrayStrategyLog> logs = logMapper.selectList(
                new LambdaQueryWrapper<GrayStrategyLog>()
                        .eq(StringUtils.isNotBlank(projectCode), GrayStrategyLog::getProjectCode, projectCode)
                        .eq(GrayStrategyLog::getTargetVersion, targetVersion)
                        .orderByDesc(GrayStrategyLog::getCreatedAt)
        );

        // 格式化返回给前端的数据
        return logs.stream().map(log -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", log.getId());
            map.put("strategyId", log.getStrategyId());
            map.put("projectCode", log.getProjectCode());
            map.put("targetVersion", log.getTargetVersion());
            map.put("changeType", log.getChangeType());
            map.put("versionBefore", log.getVersionBefore());
            map.put("versionAfter", log.getVersionAfter());
            map.put("operator", log.getOperator());
            map.put("remark", log.getRemark());
            map.put("createdAt", log.getCreatedAt());

            // 反序列化 JSON（可选）
            map.put("oldConfig", safeParseJson(log.getOldConfig()));
            map.put("newConfig", safeParseJson(log.getNewConfig()));

            return map;
        }).collect(Collectors.toList());
    }




    // ----------- 工具方法 ----------------
    private List<String> safeParseList(String json) {
        try {
            return JSON.parseArray(json, String.class);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private Map<String, Object> safeParseMap(String json) {
        try {
            return JSON.parseObject(json);
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    /**
     * 安全解析 JSON 工具
     */
    private Map<String, Object> safeParseJson(String json) {
        if (json == null || json.isEmpty()) return Collections.emptyMap();
        try {
            return JSON.parseObject(json);
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }


    private LocalDateTime parseToLocalDateTime(Object value) {
        if (value == null) return null;
        String text = value.toString();
        try {
            // 支持格式：2025-10-24T16:00:00.000Z
            return OffsetDateTime.parse(text, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalDateTime();
        } catch (Exception e) {
            // 兜底格式：2025-10-24T16:00:00 或 2025-10-24 16:00:00
            try {
                return LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (Exception ignore) {
                return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
        }
    }

    private String buildCleanJsonSnapshot(GrayStrategy strategy) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", strategy.getId());
        snapshot.put("etag", strategy.getEtag());
        snapshot.put("remark", strategy.getRemark());
        snapshot.put("startAt", strategy.getStartAt());
        snapshot.put("endAt", strategy.getEndAt());
        snapshot.put("cacheTtl", strategy.getCacheTtl());
        snapshot.put("createdAt", strategy.getCreatedAt());
        snapshot.put("createdBy", strategy.getCreatedBy());
        snapshot.put("updatedBy", strategy.getUpdatedBy());
        snapshot.put("percentage", strategy.getPercentage());
        snapshot.put("projectCode", strategy.getProjectCode());
        snapshot.put("configVersion", strategy.getConfigVersion());
        snapshot.put("targetVersion", strategy.getTargetVersion());
        snapshot.put("approvalStatus", strategy.getApprovalStatus());

        //智能反序列化 — 兼容两种情况
        Object rules = safeParse(strategy.getRulesJson());
        if (rules instanceof Map && ((Map<?, ?>) rules).isEmpty()) {
            // 如果 rulesJson 是空的，看是否有 rules 字段
            rules = safeParse(getField(strategy, "rules"));
        }
        snapshot.put("rules", rules);

        Object types = safeParse(strategy.getTypesJson());
        if (types instanceof List && ((List<?>) types).isEmpty()) {
            types = safeParse(getField(strategy, "types"));
        }
        snapshot.put("types", types);

        return JSON.toJSONString(snapshot, JSONWriter.Feature.PrettyFormat);
    }

    /**
     * 尝试从任意对象中读取某个字段的值
     */
    /**
     * 尝试从任意对象中读取某个字段的值
     */
    private String getField(Object obj, String fieldName) {
        try {
            java.lang.reflect.Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            Object val = field.get(obj);
            return val != null ? val.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 安全反序列化 JSON 字符串
     */
    private Object safeParse(String json) {
        if (json == null || json.isEmpty()) return Collections.emptyMap();
        try {
            return JSON.parse(json);
        } catch (Exception e) {
            return json; // 出错时原样返回，避免中断
        }
    }

    private int resolveCacheTtlByEnv() {
        String env = System.getProperty("spring.profiles.active", "dev");
        switch (env.toLowerCase()) {
            case "prod":
                return 300;
            case "staging":
                return 60;
            default:
                return 300;
        }
    }



}
