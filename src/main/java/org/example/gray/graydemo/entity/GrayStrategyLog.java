package org.example.gray.graydemo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 灰度配置变更日志表，对应 gray_strategy_log
 *
 * 用于记录每次灰度配置的操作链路，包括提交、审批、修改等，
 * 可用于审计、追溯配置历史。
 */
@Data
@TableName("gray_strategy_log")
public class GrayStrategyLog {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联的灰度策略ID */
    private Long strategyId;

    /** 项目标识 */
    private String projectCode;

    /** 目标版本号 */
    private String targetVersion;

    /** 变更类型：submit / approve / reject / update */
    private String changeType;

    /** 变更前的版本号 */
    private Integer versionBefore;

    /** 变更后的版本号 */
    private Integer versionAfter;

    /** 旧配置 JSON 快照（序列化存储） */
    private String oldConfig;

    /** 新配置 JSON 快照（序列化存储） */
    private String newConfig;

    /** 操作人（提交者 / 审批者） */
    private String operator;

    /** 操作备注（审批意见 / 说明） */
    private String remark;

    /** 创建时间（自动填充） */
    private LocalDateTime createdAt;
}
