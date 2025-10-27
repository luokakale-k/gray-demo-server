package org.example.gray.graydemo.controller.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 应用配置响应对象（返回给客户端的灰度判断结果）
 *
 * <p>主要字段说明：
 * <ul>
 *   <li><b>gray</b> - 是否命中灰度</li>
 *   <li><b>reason</b> - 命中原因说明（hit-gray / stable / no-config 等）</li>
 *   <li><b>version</b> - 目标版本号（对应 gray_strategy.target_version）</li>
 *   <li><b>etag</b> - 当前灰度配置签名（gray_strategy.etag）</li>
 *   <li><b>hash</b> - 本次计算结果哈希，用于客户端缓存比对</li>
 *   <li><b>configVersion</b> - 灰度配置版本号（gray_strategy.config_version）</li>
 * </ul>
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppConfigResponse {

    /** 是否灰度用户 */
    private boolean gray;

    /** 命中结果描述（hit-gray / stable / no-config / not-started 等） */
    private String reason;

    /** 灰度目标版本号 */
    private String version;

    /** 本次灰度判定的结果哈希值（客户端缓存对比使用） */
    private String hash;

    /** 配置版本号（灰度策略版本） */
    private String configVersion;

    /** 快速构造稳定响应 */
    public static AppConfigResponse stable(String reason, String version, String configVersion) {
        return new AppConfigResponse(false, reason, version, null, configVersion);
    }

    /** 快速构造命中灰度响应 */
    public static AppConfigResponse gray(String version, String hash, String configVersion) {
        return new AppConfigResponse(true, "hit-gray", version, hash, configVersion);
    }

    /** 返回 304（配置未变更）场景 */
    public static AppConfigResponse notModified(boolean gray, String hash) {
        AppConfigResponse r = new AppConfigResponse();
        r.setGray(gray); // 保持上次灰度状态
        r.setReason("not-modified");
        r.setHash(hash);
        return r;
    }

}
