package org.example.gray.graydemo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户画像（仅灰度判定需要的字段）
 */
@Data
@TableName("user_profile")
public class UserProfile {

    /** 用户ID，与业务的 userId 一致；若为字符串ID，可改为 String 并调整表结构 */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /** 渠道：xiaomi/oppo/vivo/appstore... */
    private String channel;

    /** 平台：android/ios/web */
    private String platform;

    /** 包名：如 com.demo.app */
    @TableField("package_name")
    private String packageName;

    /** 租户ID */
    @TableField("tenant_id")
    private Long tenantId;

    /** 逻辑删除：0=正常 1=删除 */
    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
