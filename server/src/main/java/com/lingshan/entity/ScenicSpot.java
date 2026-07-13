/**
 * 景区景点实体类
 * 映射 scenic_spot 表，存储景区内所有景点的结构化信息
 */
package com.lingshan.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "scenic_spot")
public class ScenicSpot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 50)
    private String area;

    @Column(length = 20)
    private String code;

    @Column(length = 100)
    private String name;

    @Column(length = 500)
    private String location;

    @Column(length = 500)
    private String feature;

    @Column(length = 500, name = "function_desc")
    private String function;

    @Column(length = 1000)
    private String culture;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String experience;

    @Column(columnDefinition = "TEXT")
    private String notice;

    @Column(length = 500)
    private String policy;

    @Column(length = 500)
    private String imageUrl;

    @Column(length = 100)
    private String category;

    private Integer sortOrder;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
