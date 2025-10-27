package org.example.gray.graydemo.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.example.gray.graydemo.common.GrayRedisKeys;
import org.example.gray.graydemo.controller.dto.AppConfigRequest;
import org.example.gray.graydemo.controller.dto.AppConfigResponse;
import org.example.gray.graydemo.entity.GrayStrategy;
import org.example.gray.graydemo.entity.UserProfile;
import org.example.gray.graydemo.mapper.GrayStrategyMapper;
import org.example.gray.graydemo.model.GrayConfig;
import org.example.gray.graydemo.util.RedisUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 灰度配置服务（核心逻辑层）
 *
 * <p>职责：
 * <ul>
 *   <li>从 Redis 读取灰度配置缓存</li>
 *   <li>缓存未命中时从数据库加载并写入 Redis</li>
 *   <li>根据配置规则计算当前用户是否命中灰度</li>
 *   <li>返回用于前端或 Nginx 判断的 grayFlag 与版本信息</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConfigService {

    private final RedisUtils redisUtils;
    private final GrayStrategyMapper grayStrategyMapper;
    private final ObjectMapper objectMapper;
    private final UserProfileService userProfileService;
    private final GrayWhitelistService grayWhitelistService;

    /**
     * 获取灰度配置结果
     * @param req 请求参数：projectCode、version、userId 等
     * @return 灰度判定结果
     */
    public AppConfigResponse getAppConfig(AppConfigRequest req) {
        // Redis Key 按项目维度存储当前生效配置
        String cfgKey = GrayRedisKeys.config(req.getProjectCode());

        // Redis → DB 加载当前生效配置（仅 approved）
        GrayStrategy config = redisUtils.get(cfgKey, GrayStrategy.class);
        if (config == null) {
            config = grayStrategyMapper.selectApprovedConfig(req.getProjectCode(), req.getVersion());
            if (config != null) {
                // === 使用 cache_ttl 字段 ===
                int ttlSeconds = (config.getCacheTtl() == null || config.getCacheTtl() < 5)
                        ? 5   // 默认至少缓存5秒，避免频繁访问DB
                        : config.getCacheTtl();
                redisUtils.set(cfgKey, config, ttlSeconds);
            }
        }

        // 无配置：走旧版本
        if (config == null) {
            return defaultStableResponse(req.getVersion(), "no-gray-config");
        }

        // 未到生效时间：稳定
        if (config.getStartAt() != null && LocalDateTime.now().isBefore(config.getStartAt())) {
            return stableResponse("gray-not-started", config);
        }

        // 解析 JSON → 业务配置
        GrayConfig grayCfg = parseGrayConfig(config);

        // 加载用户画像（渠道/平台/包名/租户）
        UserProfile profile = userProfileService.loadByUserId(req.getUserId());

        // 若用户画像都没有，无法命中维度，直接稳定
        if (profile == null) {
            return stableResponse("user-profile-missing", config);
        }

        // 尝试取用户灰度缓存
        String userKey = GrayRedisKeys.userResult(req.getProjectCode(), req.getUserId());
        AppConfigResponse cached = redisUtils.get(userKey, AppConfigResponse.class);

        if (cached != null) {
            // 如果客户端没传 hash，直接使用缓存结果即可（节省重算）
            if (!StringUtils.hasText(req.getClientHash())) {
                log.info("[GrayConfig] user={} 未上传 clientHash，直接返回缓存结果", req.getUserId());
                return cached;
            }

            // 如果客户端上传的 hash 与缓存一致 -> 配置未变化
            if (cached.getHash() != null && cached.getHash().equals(req.getClientHash())) {
                log.info("[GrayConfig] user={} cache命中 & hash一致 -> 返回缓存", req.getUserId());
                return AppConfigResponse.notModified(cached.isGray(), cached.getHash());
            }

            // hash 不一致（说明配置或命中状态变了） -> 继续往下计算
            log.info("[GrayConfig] user={} 缓存存在但 hash 不一致 (clientHash={}, serverHash={})，重新计算",
                    req.getUserId(), req.getClientHash(), cached.getHash());
        }


        // 多维度命中 + 用户比例(hash)
        boolean grayFlag = hitAllDimensionsThenUserHash(req.getUserId(), profile, grayCfg, config);

        // 计算hash用于客户端比对
        String hash = DigestUtils.sha1Hex(req.getUserId() + "|" + config.getEtag() + "|" + grayFlag);

        // 生成响应并缓存
        AppConfigResponse resp = new AppConfigResponse(grayFlag,
                grayFlag ? "hit-gray" : "stable",
                config.getTargetVersion(),
                hash,
                String.valueOf(config.getConfigVersion()));

        redisUtils.set(userKey, resp, config.getCacheTtl());

        return resp;
    }

    /**
     * 解析 JSON 配置（rulesJson / typesJson）
     * @param cfg GrayStrategy 原始配置
     * @return GrayConfig 业务对象
     */
    private GrayConfig parseGrayConfig(GrayStrategy cfg) {
        try {
            GrayConfig gc = new GrayConfig();
            if (StringUtils.hasText(cfg.getRulesJson())) {
                // rulesJson 形如：{"user":{"mode":"hash","percentage":10},"channel":["xiaomi"],"platform":["android"],"pkg":["com.demo"],"tenant":["1","2"]}
                GrayConfig.Rules rules = objectMapper.readValue(cfg.getRulesJson(), GrayConfig.Rules.class);
                gc.setRules(rules);
            }
            if (StringUtils.hasText(cfg.getTypesJson())) {
                List<String> types = objectMapper.readValue(
                        cfg.getTypesJson(),
                        new TypeReference<List<String>>() {}
                );
                gc.setTypes(types);
            }
            return gc;
        } catch (Exception e) {
            log.error("parseGrayConfig error, project={}, err={}", cfg.getProjectCode(), e.getMessage());
            return new GrayConfig();
        }
    }

    /**
     * 严格顺序：
     *  1) 若 types 启用了某维度（channel/platform/pkg/tenant），则用户该维度必须命中 rules 中的集合；
     *     - 若该维度启用但集合为空，视为“无任何人命中”，直接失败
     *  2) 前述维度全部命中后，若启用了 user 维度且 mode=hash，则再做比例命中
     *  3) 若 user 维度未启用，则维度全部命中即视为灰度（满足“都开启时再hash”的规则，也兼容“未开启user”的场景）
     */
    private boolean hitAllDimensionsThenUserHash(String userId, UserProfile p, GrayConfig cfg, GrayStrategy strategy) {
        if (cfg == null || cfg.getRules() == null || CollectionUtils.isEmpty(cfg.getTypes())) {
            return false; // 未配置任何类型 → 不命中
        }

        GrayConfig.Rules rules = cfg.getRules();
        List<String> types = cfg.getTypes();

        // 维度：channel
        if (types.contains("channel")) {
            if (rules.getChannel() == null || rules.getChannel().isEmpty()) return false;
            if (!rules.getChannel().contains(nullToEmpty(p.getChannel()))) return false;
        }

        // 维度：platform
        if (types.contains("platform")) {
            if (rules.getPlatform() == null || rules.getPlatform().isEmpty()) return false;
            if (!rules.getPlatform().contains(nullToEmpty(p.getPlatform()))) return false;
        }

        // 维度：pkg（包名）
        if (types.contains("package")) { // 若 types 里写的是 "package"
            if (rules.getPkg() == null || rules.getPkg().isEmpty()) return false;
            if (!rules.getPkg().contains(nullToEmpty(p.getPackageName()))) return false;
        } else if (types.contains("pkg")) { // 或者统一使用 "pkg"
            if (rules.getPkg() == null || rules.getPkg().isEmpty()) return false;
            if (!rules.getPkg().contains(nullToEmpty(p.getPackageName()))) return false;
        }

        // 维度：tenant（注意：rules 里通常是字符串ID，这里转成字符串比较）
        if (types.contains("tenant")) {
            if (rules.getTenant() == null || rules.getTenant().isEmpty()) return false;
            String userTenant = p.getTenantId() == null ? "" : String.valueOf(p.getTenantId());
            if (!rules.getTenant().contains(userTenant)) return false;
        }

        // 所有维度命中后 → 检查用户灰度规则（前提是启用了 user 维度）
        if (types.contains("user")) {
            GrayConfig.UserRule userRule = rules.getUser();
            if (userRule != null) {
                //名单启用且用户在白名单中 → 直接灰度
                if (Boolean.TRUE.equals(userRule.getWhitelistEnabled())) {
                    boolean inWhite = grayWhitelistService.isUserInWhitelist(strategy.getProjectCode(), strategy.getId(), userId);
                    if (inWhite) {
                        log.debug("用户 {} 命中白名单 -> 直接灰度", userId);
                        return true;
                    }
                }

                // 取 ID 尾号判断
                if ("hash".equalsIgnoreCase(userRule.getMode())) {
                    int ratio = userRule.getPercentage() == null ? 0 : Math.max(0, Math.min(100, userRule.getPercentage()));

                    // 取ID后两位数字
                    int lastTwo = extractLastTwoDigits(userId);

                    log.info("[GrayConfig] user={} hash模式命中判定，percentage={}%，ID后两位={}，阈值={}",
                            userId, ratio, lastTwo, ratio);

                    return lastTwo < ratio;
                }
            }
        }

        return true;
    }

    private String nullToEmpty(String s) { return s == null ? "" : s; }

    private AppConfigResponse defaultStableResponse(String clientVersion, String reason) {
        return new AppConfigResponse(false, reason, clientVersion, "", "0");
    }

    private AppConfigResponse stableResponse(String reason, GrayStrategy cfg) {
        String version = cfg != null ? cfg.getTargetVersion() : "";
        String configVer = cfg != null ? String.valueOf(cfg.getConfigVersion()) : "0";
        return new AppConfigResponse(false, reason, version, "", configVer);
    }

    /**
     * 从 userId 提取后两位数字
     * - 如果 userId 是纯数字 → 直接取模 100
     * - 如果包含字母 → 取数字部分再取模；都没有数字则 hashCode 降级
     */
    private int extractLastTwoDigits(String userId) {
        try {
            // 优先尝试直接转数字
            long val = Long.parseLong(userId.replaceAll("[^0-9]", ""));
            return (int) (val % 100);
        } catch (NumberFormatException e) {
            // 降级：非纯数字ID，比如UUID → 用 hashCode 稳定取模
            return Math.abs(userId.hashCode() % 100);
        }
    }
}
