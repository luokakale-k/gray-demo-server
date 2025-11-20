package org.example.gray.graydemo.common;

import java.util.Locale;

/**
 * 统一管理灰度相关的 Redis Key，避免散落硬编码。
 *
 * 命名规范：
 *   前缀固定使用 "gray" 作为命名空间，分段用 ":"，小写、短横线风格。
 *   例：gray:cfg:license-center
 *
 * 约定的 key：
 *  - 配置快照：        gray:cfg:{projectCode}
 *  - 配置版本：        gray:cfg:ver:{projectCode}
 *  - 配置加载锁：      gray:cfg:lock:{projectCode}
 *  - 用户命中结果：    gray:user:res:{projectCode}:{userId}
 *  - 用户桶缓存(可选)： gray:user:bkt:{projectCode}:{bucketId}
 *  - 白名单集合(可选)： gray:white:set:{projectCode}
 *  - 审批事件流(可选)： gray:audit:stream:{projectCode}
 */
public final class GrayRedisKeys {

    private GrayRedisKeys() {}

    /** 灰度配置快照（整份 JSON 配置） */
    public static String config(String projectCode) {
        return ns("gray", "cfg", norm(projectCode));
    }

    /** 单用户灰度判定结果（热点缓存，带TTL） */
    public static String userResult(String projectCode, String userId) {
        return ns("gray", "user", norm(projectCode), norm(userId));
    }

    /** 灰度配置版本（仅存一个版本号/etag，便于客户端快速对比） */
    public static String configVersion(String projectCode) {
        return ns("gray", "cfg", "ver", norm(projectCode));
    }

    /** 灰度配置加载分布式锁（DB→Redis落盘时用） */
    public static String configLoadLock(String projectCode) {
        return ns("gray", "cfg", "lock", norm(projectCode));
    }


    /** 按桶缓存（可选：减少 key 数量，例如 1000 人/桶） */
    public static String userBucket(String projectCode, int bucketId) {
        return ns("gray", "user", "bkt", norm(projectCode), String.valueOf(bucketId));
    }

    /** 白名单集合（可选：Redis Set，用于快速判断） */
    public static String whitelistSet(String projectCode) {
        return ns("gray", "white", "set", norm(projectCode));
    }

    /** 审批事件流（可选：Redis Stream，用于异步刷新/审计） */
    public static String approvalStream(String projectCode) {
        return ns("gray", "audit", "stream", norm(projectCode));
    }

    /** 用户登录态 Key */
    public static String userLogin(Long userId) {
        return ns("gray", "user", "login", String.valueOf(userId));
    }

    /** 用户登出时间 Key（用于单点退出） */
    public static String userLogout(Long userId) {
        return ns("sso", "user", "logout", String.valueOf(userId));
    }


    // ----------------- 工具方法 -----------------

    /** 统一拼接命名空间，使用 ':' 分割 */
    private static String ns(String... parts) {
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(':');
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    /**
     * 规范化片段：
     * - 去首尾空格
     * - 转小写
     * - 连续空白替换为 '-'
     * - 过滤冒号（避免与分隔符冲突）
     */
    private static String norm(String s) {
        if (s == null) return "null";
        String v = s.trim().toLowerCase(Locale.ROOT);
        v = v.replaceAll("\\s+", "-");
        v = v.replace(":", "_");
        return v;
    }
}
