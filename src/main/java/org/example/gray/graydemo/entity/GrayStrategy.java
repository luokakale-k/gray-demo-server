package org.example.gray.graydemo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 灰度策略实体类，对应表 gray_strategy
 *
 * <p>该表用于管理项目的灰度配置与审批状态。
 * 每一次配置提交都会生成一条记录，并进入审批流程。
 * 审批通过的配置代表灰度生效。</p>
 *
 * <p>状态说明：
 * <ul>
 *   <li>approvalStatus = "pending"   → 待审批（配置刚提交）</li>
 *   <li>approvalStatus = "approved"  → 审批通过（配置生效）</li>
 *   <li>approvalStatus = "rejected"  → 审批驳回（未生效）</li>
 * </ul>
 * </p>
 */
@Data
@TableName("gray_strategy")
public class GrayStrategy {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 项目标识，例如 license-center，用于区分不同项目的灰度配置 */
    private String projectCode;

    /** 配置版本号（每次提交或审批通过 +1） */
    private Integer configVersion;

    /** 配置签名 / 哈希，用于唯一标识配置（由服务端生成） */
    private String etag;

    /** 审批状态：pending(待审批) / approved(已通过) / rejected(已驳回) */
    private String approvalStatus;

    /** 灰度目标版本号，例如 v5.8.0 */
    private String targetVersion;

    /** 灰度比例（0~100），控制命中灰度的用户占比 */
    private Integer percentage;

    /** 生效开始时间（可为空） */
    private LocalDateTime startAt;

    /** 生效结束时间（可为空） */
    private LocalDateTime endAt;

    /** 灰度备注说明（业务用途说明或审批备注） */
    private String remark;

    /** 启用的维度列表 JSON（如 ["user","channel","tenant"]） */
    private String typesJson;

    /** 灰度规则 JSON（包括用户、渠道、租户、白名单等配置） */
    private String rulesJson;

    /** 缓存有效期（秒），用于边缘节点缓存刷新控制 */
    private Integer cacheTtl;

    /** 创建人（通常为发起配置提交的用户） */
    private String createdBy;

    /** 最后修改人（审批人或编辑者） */
    private String updatedBy;

    /** 创建时间（默认自动填充） */
    private LocalDateTime createdAt;

    /** 更新时间（自动更新） */
    private LocalDateTime updatedAt;

    /** 是否逻辑删除：0=正常，1=已删除 */
    @TableLogic
    private Integer isDeleted;
}
