/**
 * 应用全局配置类
 * 管理文件上传路径、DeepSeek API等核心配置参数
 */
package com.lingshan.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppConfig {
    /** 文件上传配置 */
    private Upload upload = new Upload();
    /** DeepSeek AI API配置 */
    private Deepseek deepseek = new Deepseek();
    /** 管理后台密钥配置 */
    private Admin admin = new Admin();

    @Data
    public static class Upload {
        /** 文件上传根目录，使用项目内目录避免权限问题 */
        private String dir = "d:/实验D/uploads";
    }

    @Data
    public static class Deepseek {
        /** DeepSeek API密钥 */
        private String apiKey;
        /** DeepSeek API请求地址 */
        private String apiUrl = "https://api.deepseek.com/v1";
        /** 模型名称 */
        private String model = "deepseek-chat";
    }

    @Data
    public static class Admin {
        /** 管理后台登录密钥 */
        private String secretKey = "admin123456";
    }
}
