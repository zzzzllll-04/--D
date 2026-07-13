/**
 * 管理后台认证拦截器
 * 拦截 /api/admin/** 请求，验证 X-Admin-Token
 * 放行 /api/admin/auth/** 登录相关接口
 */
package com.lingshan.config;

import com.lingshan.controller.AuthController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AuthController authController;

    public AdminAuthInterceptor(AuthController authController) {
        this.authController = authController;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        String path = request.getRequestURI();
        String method = request.getMethod();

        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(method)) return true;

        // 放行登录接口
        if (path.startsWith("/api/admin/auth/")) return true;

        // 验证 token
        String token = request.getHeader("X-Admin-Token");
        if (authController.isValidToken(token)) return true;

        // 未授权
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"error\":\"未授权，请先登录\",\"code\":401}");
        return false;
    }
}
