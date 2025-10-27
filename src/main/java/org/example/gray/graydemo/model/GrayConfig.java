package org.example.gray.graydemo.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 灰度配置模型（业务逻辑层使用）
 *
 * <p>该类不是数据库实体，而是从 GrayStrategy 中的 JSON 字段
 * （rulesJson、typesJson）反序列化得到的对象，
 * 用于灰度匹配逻辑判断。</p>
 *
 * <p>在数据库中，灰度配置会以字符串形式保存：
 * <ul>
 *   <li>typesJson  →  ["user","channel","tenant"]</li>
 *   <li>rulesJson  →  {"user": {...}, "channel": [...], ...}</li>
 * </ul>
 * 程序在加载时会将这些 JSON 反序列化为 GrayConfig 对象，方便直接使用。</p>
 */
@Data
public class GrayConfig {

    /** 启用的灰度类型集合，例如 ["user","channel","tenant"] */
    private List<String> types;

    /** 灰度规则配置，包含各维度的规则 */
    private Rules rules;

    /**
     * 灰度规则集合，用于描述各维度的命中逻辑
     * <ul>
     *     <li>user：按用户灰度规则（比例 / 白名单）</li>
     *     <li>channel：渠道灰度规则（指定渠道命中）</li>
     *     <li>tenant：租户灰度规则</li>
     *     <li>platform：平台灰度规则（如 Android/iOS/Web）</li>
     *     <li>pkg：包名灰度规则（如不同 App 包区分）</li>
     * </ul>
     */
    @Data
    public static class Rules {
        /** 用户维度规则 */
        private UserRule user;

        /** 渠道维度规则，例如 ["xiaomi","oppo","vivo"] */
        private List<String> channel;

        /** 租户维度规则 */
        private List<String> tenant;

        /** 平台维度规则（android / ios / web） */
        private List<String> platform;

        /**
         * 包名维度规则（如 com.demo.app）
         * - 数据库存的 JSON 键可能是 "package" 或 "pkg"
         * - @JsonAlias 可兼容多种键名
         */
        @JsonProperty("package")
        @JsonAlias({"pkg"})
        private List<String> pkg;
    }

    /**
     * 用户维度灰度规则
     * <ul>
     *     <li>mode：灰度模式（hash / whitelist）</li>
     *     <li>percentage：灰度比例（0~100）</li>
     *     <li>whitelistEnabled：是否启用白名单</li>
     * </ul>
     * 当 mode=hash 时，系统根据 userId 的 hash 值决定是否命中；
     * 当 whitelistEnabled=true 时，可单独维护白名单用户命中规则。
     */
    @Data
    public static class UserRule {
        /** 模式：hash（按比例）/ whitelist（白名单） */
        private String mode;

        /** 灰度命中比例（0~100），用于 hash 模式 */
        private Integer percentage;

        /** 是否启用白名单（true=启用白名单匹配） */
        private Boolean whitelistEnabled;
    }
}
