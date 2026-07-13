/**
 * 公开API控制器
 * 提供游客端可访问的公开接口
 */
package com.lingshan.controller;

import com.lingshan.entity.AvatarConfig;
import com.lingshan.service.AvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final AvatarService avatarService;

    /** 获取当前激活的数字人模型配置（公开接口） */
    @GetMapping("/avatar")
    public AvatarConfig getActiveAvatar() {
        return avatarService.getActiveAvatar();
    }
}
