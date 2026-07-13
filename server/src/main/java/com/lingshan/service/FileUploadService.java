/**
 * 文件上传通用服务
 * 所有文件统一存储到 D:/uploads 目录，支持图片和文档上传
 */
package com.lingshan.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;

@Service
public class FileUploadService {

    /** 统一上传根目录 — 使用项目内目录避免Windows权限问题 */
    private final String uploadDir = "d:/实验D/uploads";

    /**
     * 上传文件到指定子目录
     *
     * @param file    上传的文件
     * @param subDir  子目录名称（如 images、documents、audio 等）
     * @return 包含文件名、URL和路径的结果Map
     */
    public Map<String, String> upload(MultipartFile file, String subDir) {
        try {
            String originalName = file.getOriginalFilename();
            if (originalName == null || originalName.isEmpty()) {
                originalName = "unknown.dat";
            }

            File dir = new File(uploadDir, subDir != null ? subDir : "general");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new RuntimeException("无法创建上传目录: " + dir.getAbsolutePath());
            }

            String fileName = UUID.randomUUID().toString().substring(0, 8)
                    + "_" + originalName;
            File dest = new File(dir, fileName);
            file.transferTo(dest);

            Map<String, String> result = new LinkedHashMap<>();
            result.put("fileName", originalName);
            result.put("storedName", fileName);
            result.put("url", "/uploads/" + (subDir != null ? subDir + "/" : "") + fileName);
            result.put("path", dest.getAbsolutePath());
            result.put("size", String.valueOf(file.getSize()));
            return result;
        } catch (Exception e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }
}
