/**
 * 数字人形象配置实体类
 * 映射 avatar_config 表，管理数字人的外观、服装、声音等配置参数
 */
package com.lingshan.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "avatar_config")
public class AvatarConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String name;

    @Column(length = 500)
    private String vrmPath;

    @Column(length = 500)
    private String previewImage;

    @Column(length = 100)
    private String voiceModel;

    /** 语速参数，默认1.0 */
    private Double voiceSpeed;

    /** 语调参数，默认1.0 */
    private Double voicePitch;

    @Column(length = 500)
    private String backgroundImage;

    @Column(length = 500)
    private String welcomeMessage;

    /** 是否为当前激活使用的形象 */
    private Boolean active;

    // ============ 新增：模型姿态配置 ============
    /** 模型Y轴旋转角度（弧度），用于调整朝向 */
    private Double rotationY;

    /** 模型X轴位置偏移 */
    private Double positionX;

    /** 模型Y轴位置偏移 */
    private Double positionY;

    /** 模型Z轴位置偏移 */
    private Double positionZ;

    /** 左臂骨骼名称（用于调整手臂姿态） */
    private String leftArmBone;

    /** 右臂骨骼名称（用于调整手臂姿态） */
    private String rightArmBone;

    /** 是否需要反转手臂参数 */
    private Boolean reverseArmParams;

    // ============================================

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
