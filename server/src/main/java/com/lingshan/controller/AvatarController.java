/**
 * 数字人形象管理控制器
 * 提供数字人外观配置、服装管理、声音设置的API接口
 */
package com.lingshan.controller;

import com.lingshan.entity.AvatarConfig;
import com.lingshan.service.AvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/admin/avatar")
@RequiredArgsConstructor
public class AvatarController {

    private final AvatarService avatarService;

    /** 获取所有数字人形象配置列表 */
    @GetMapping
    public List<AvatarConfig> list() {
        return avatarService.getAllAvatars();
    }

    /** 获取当前激活使用的数字人形象 */
    @GetMapping("/active")
    public AvatarConfig getActive() {
        return avatarService.getActiveAvatar();
    }

    /** 创建新的数字人形象配置 */
    @PostMapping
    public AvatarConfig create(@RequestBody AvatarConfig config) {
        return avatarService.createAvatar(config);
    }

    /** 更新数字人形象配置 */
    @PutMapping("/{id}")
    public AvatarConfig update(@PathVariable Long id, @RequestBody AvatarConfig config) {
        config.setId(id);
        return avatarService.updateAvatar(config);
    }

    /** 上传数字人相关文件（模型、预览图等） */
    @PostMapping("/upload")
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) {
        return avatarService.uploadFile(file);
    }
}
