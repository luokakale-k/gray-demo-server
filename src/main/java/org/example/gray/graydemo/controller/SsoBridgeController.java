package org.example.gray.graydemo.controller;

import lombok.RequiredArgsConstructor;
import org.example.gray.graydemo.common.Result;
import org.example.gray.graydemo.config.GrayAppProperties;
import org.example.gray.graydemo.util.JwtUtil;
import org.example.gray.graydemo.util.RestClient;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/sso")
@RequiredArgsConstructor
public class SsoBridgeController {

    private final GrayAppProperties grayAppProperties;
    private final JwtUtil jwtUtil;

    @PostMapping("/verifyCode")
    public Result<?> verifyCode(@RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        System.out.println("Verifying SSO code: " + code);

        // 读取 appId（从配置）
        String appId = grayAppProperties.getAppId();
        // 调用认证中心 /sso/code/verify
        String ssoUrl = "http://localhost:8085/sso/code/verify";

        Map<String, Object> payload = new HashMap<>();
        payload.put("code", code);
        payload.put("appId", appId);
        System.out.println("[SSO Bridge] 发送请求到认证中心，URL：" + ssoUrl + "，Payload：" + payload);

        Map<String, Object> ssoResp = RestClient.postJson(ssoUrl, payload);
        System.out.println("[SSO Bridge] 响应结果：" + ssoResp);

        if (ssoResp == null) {
            return Result.fail("认证中心无响应");
        }

        if (!Boolean.TRUE.equals(ssoResp.get("success"))) {
            String msg = ssoResp.get("message") != null
                    ? ssoResp.get("message").toString()
                    : "认证失败";
            int codeNum = ssoResp.get("code") instanceof Number
                    ? ((Number) ssoResp.get("code")).intValue()
                    : 500;
            return Result.fail(codeNum, msg);
        }


        Map<String, Object> data = (Map<String, Object>) ssoResp.get("data");
        if (data == null) {
            return Result.fail("认证中心返回空数据");
        }

        Long userId = ((Number) data.get("userId")).longValue();
        String username = (String) data.get("username");

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("fromSSO", true);
        String token = jwtUtil.generateToken(claims);

        // 返回统一结构
        Map<String, Object> resultData = new HashMap<>();
        resultData.put("token", token);
        resultData.put("user", data);

        return Result.ok(resultData);
    }
}
