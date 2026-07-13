/**
 * 管理后台认证控制器
 * 提供密钥验证和登录接口
 */
package com.lingshan.controller;

import com.lingshan.config.AppConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AppConfig appConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();
    /** 已验证的 token 缓存 */
    private final Map<String, Boolean> validTokens = new ConcurrentHashMap<>();

    /**
     * 管理后台登录：验证密钥，返回 token
     */
    @PostMapping("/login")
    public Map<String, Object> login(HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            // 直接从 InputStream 读取 body，避免 @RequestBody 与拦截器冲突
            Map<String, String> body = objectMapper.readValue(request.getInputStream(), Map.class);
            String secretKey = body.get("secretKey");
            String expected = appConfig.getAdmin().getSecretKey();

            if (expected != null && expected.equals(secretKey)) {
                String token = UUID.randomUUID().toString();
                validTokens.put(token, true);
                result.put("success", true);
                result.put("token", token);
                result.put("message", "登录成功");
            } else {
                result.put("success", false);
                result.put("message", "密钥错误");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "请求解析失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 验证 token 是否有效（供拦截器调用）
     */
    public boolean isValidToken(String token) {
        return token != null && validTokens.containsKey(token);
    }

    /**
     * 退出登录，注销 token
     */
    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader("X-Admin-Token") String token) {
        validTokens.remove(token);
        return Map.of("message", "已退出");
    }

    /** 修改管理后台密码 */
    @PostMapping("/change-password")
    public Map<String, Object> changePassword(@RequestHeader("X-Admin-Token") String token,
                                               HttpServletRequest request) {
        if (!isValidToken(token)) {
            return Map.of("success", false, "message", "未授权");
        }
        try {
            Map<String, String> body = objectMapper.readValue(request.getInputStream(), Map.class);
            String newPassword = body.get("newPassword");
            if (newPassword == null || newPassword.length() < 6) {
                return Map.of("success", false, "message", "新密码至少6位");
            }
            appConfig.getAdmin().setSecretKey(newPassword);
            return Map.of("success", true, "message", "密码修改成功");
        } catch (Exception e) {
            return Map.of("success", false, "message", "请求解析失败");
        }
    }
}
