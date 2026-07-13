/**
 * 数字人形象管理服务
 * 负责数字人外观配置、服装管理、声音参数调整等核心功能
 */
package com.lingshan.service;

import com.lingshan.entity.AvatarConfig;
import com.lingshan.repository.AvatarConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AvatarService {

    private final AvatarConfigRepository avatarConfigRepository;
    /** 统一文件上传目录：项目内uploads目录，与FileUploadService保持一致 */
    private final String uploadDir = "d:/实验D/uploads";

    /**
     * 获取当前激活使用的数字人形象配置
     * 如果没有激活配置，返回系统默认配置（兼容旧模型 monk.vrm）
     */
    public AvatarConfig getActiveAvatar() {
        return avatarConfigRepository.findByActiveTrue().orElseGet(() -> {
            // 兼容旧模型：monk.vrm 导出时面向正确方向，无需旋转
            AvatarConfig defaults = new AvatarConfig();
            defaults.setName("灵山导游 · 小灵");
            defaults.setVrmPath("/vrm/monk.vrm");
            defaults.setRotationY(0.0);
            defaults.setPositionY(-0.70);
            defaults.setVoiceModel("female_warm");
            defaults.setVoiceSpeed(1.0);
            defaults.setVoicePitch(1.0);
            defaults.setReverseArmParams(false);
            defaults.setLeftArmBone("leftUpperArm");
            defaults.setRightArmBone("rightUpperArm");
            defaults.setWelcomeMessage("阿弥陀佛，欢迎施主来到灵山圣境！我是您的智慧导游小灵，愿为您解惑引路，伴您畅游灵山。");
            return defaults;
        });
    }

    /**
     * 获取所有数字人形象配置列表
     */
    public List<AvatarConfig> getAllAvatars() {
        return avatarConfigRepository.findAll();
    }

    /**
     * 创建新的数字人形象配置
     */
    public AvatarConfig createAvatar(AvatarConfig config) {
        applyPoseDefaults(config);
        config.setCreateTime(java.time.LocalDateTime.now());
        config.setUpdateTime(java.time.LocalDateTime.now());
        return avatarConfigRepository.save(config);
    }

    /**
     * 为新形象填充姿态默认值（未显式配置时）
     */
    private void applyPoseDefaults(AvatarConfig config) {
        String path = config.getVrmPath();
        boolean isLegacyMonk = "/vrm/monk.vrm".equals(path);

        if (config.getRotationY() == null) {
            config.setRotationY(isLegacyMonk ? 0.0 : Math.PI);
        }
        if (config.getPositionY() == null) {
            config.setPositionY(-0.70);
        }
        if (config.getPositionX() == null) {
            config.setPositionX(0.0);
        }
        if (config.getPositionZ() == null) {
            config.setPositionZ(0.0);
        }
        if (config.getReverseArmParams() == null) {
            config.setReverseArmParams(false);
        }
        if (config.getLeftArmBone() == null) {
            config.setLeftArmBone("leftUpperArm");
        }
        if (config.getRightArmBone() == null) {
            config.setRightArmBone("rightUpperArm");
        }
    }

    /**
     * 更新数字人形象配置
     * 支持更新外观、服装、声音等所有参数，激活新形象时自动停用旧形象
     */
    public AvatarConfig updateAvatar(AvatarConfig updated) {
        AvatarConfig existing = avatarConfigRepository.findById(updated.getId())
                .orElseThrow(() -> new RuntimeException("形象配置不存在"));

        // 逐一更新不为null的字段
        if (updated.getName() != null) existing.setName(updated.getName());
        if (updated.getVrmPath() != null) existing.setVrmPath(updated.getVrmPath());
        if (updated.getPreviewImage() != null) existing.setPreviewImage(updated.getPreviewImage());
        if (updated.getVoiceModel() != null) existing.setVoiceModel(updated.getVoiceModel());
        if (updated.getVoiceSpeed() != null) existing.setVoiceSpeed(updated.getVoiceSpeed());
        if (updated.getVoicePitch() != null) existing.setVoicePitch(updated.getVoicePitch());
        if (updated.getBackgroundImage() != null) existing.setBackgroundImage(updated.getBackgroundImage());
        if (updated.getWelcomeMessage() != null) existing.setWelcomeMessage(updated.getWelcomeMessage());
        if (updated.getActive() != null) existing.setActive(updated.getActive());
        // 姿态配置字段
        if (updated.getRotationY() != null) existing.setRotationY(updated.getRotationY());
        if (updated.getPositionX() != null) existing.setPositionX(updated.getPositionX());
        if (updated.getPositionY() != null) existing.setPositionY(updated.getPositionY());
        if (updated.getPositionZ() != null) existing.setPositionZ(updated.getPositionZ());
        if (updated.getReverseArmParams() != null) existing.setReverseArmParams(updated.getReverseArmParams());
        if (updated.getLeftArmBone() != null) existing.setLeftArmBone(updated.getLeftArmBone());
        if (updated.getRightArmBone() != null) existing.setRightArmBone(updated.getRightArmBone());

        // 激活新形象时，先将所有其他形象设为非激活状态
        if (Boolean.TRUE.equals(updated.getActive())) {
            avatarConfigRepository.findByActiveTrue().ifPresent(a -> {
                a.setActive(false);
                avatarConfigRepository.save(a);
            });
        }

        existing.setUpdateTime(java.time.LocalDateTime.now());
        return avatarConfigRepository.save(existing);
    }

    /**
     * 上传数字人相关文件（预览图、服装图片等）
     * 文件统一存储到 uploads/avatars/ 目录
     */
    public Map<String, String> uploadFile(MultipartFile file) {
        try {
            File dir = new File(uploadDir, "avatars");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new RuntimeException("无法创建上传目录: " + dir.getAbsolutePath());
            }

            String fileName = UUID.randomUUID().toString().substring(0, 8) + "_" + file.getOriginalFilename();
            File dest = new File(dir, fileName);
            file.transferTo(dest);

            String relativeUrl = "/uploads/avatars/" + fileName;
            Map<String, String> result = new LinkedHashMap<>();
            result.put("fileName", file.getOriginalFilename());
            result.put("url", relativeUrl);
            result.put("path", relativeUrl);  // 兼容前端期望的字段名
            result.put("storedName", fileName);
            result.put("size", String.valueOf(file.getSize()));
            return result;
        } catch (Exception e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }
}
