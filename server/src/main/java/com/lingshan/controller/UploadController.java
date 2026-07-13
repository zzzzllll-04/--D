/**
 * 通用文件上传控制器
 * 支持图片、文档、音频等各类文件上传
 * 所有上传文件统一存储至 D:/uploads 目录
 */
package com.lingshan.controller;

import com.lingshan.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UploadController {

    private final FileUploadService fileUploadService;

    /**
     * 通用文件上传接口
     */
    @PostMapping("/upload")
    public Map<String, String> upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam(defaultValue = "general") String type) {
        log.info("[Upload] 收到文件: name={}, size={}, type={}",
            file.getOriginalFilename(), file.getSize(), type);
        return fileUploadService.upload(file, type);
    }

    /** 测试多部分上传最简版 */
    @PostMapping("/upload-simple")
    public Map<String, Object> uploadSimple(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("name", file.getOriginalFilename());
        result.put("size", file.getSize());
        return result;
    }

    /** 测试写入文件 */
    @PostMapping("/upload-test-write")
    public Map<String, Object> uploadTestWrite(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            File dir = new File("d:/实验D/uploads/test-write");
            dir.mkdirs();
            File dest = new File(dir, file.getOriginalFilename());
            file.transferTo(dest);
            result.put("ok", true);
            result.put("path", dest.getAbsolutePath());
            result.put("size", dest.length());
        } catch (Exception e) {
            result.put("ok", false);
            result.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return result;
    }
}
