package org.example.gray.graydemo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 灰度用户白名单实体类
 * 用于标识被强制纳入灰度的用户
 */
@Data
@TableName("gray_whitelist")
public class GrayWhitelist {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 项目标识，如 license-center */
    private String projectCode;

    /** 灰度策略ID（gray_strategy.id） */
    private Long strategyId;

    /** 用户唯一标识（可为 userId 或 deviceId） */
    private String userId;

    /** 来源方式：upload=文件导入 / manual=手动添加 / sync=系统同步 */
    private String source;

    /** 操作人 */
    private String createdBy;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
