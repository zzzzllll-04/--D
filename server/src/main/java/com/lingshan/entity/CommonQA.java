/**
 * 常见问答实体类
 * 映射 common_qa 表，存储景区常见问题及标准答案，作为本地知识库核心数据
 */
package com.lingshan.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "common_qa")
public class CommonQA {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 500)
    private String question;

    @Column(columnDefinition = "TEXT")
    private String answer;

    @Column(length = 50)
    private String category;

    @Column(length = 200)
    private String keywords;

    private Integer viewCount;

    private Integer helpfulCount;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
