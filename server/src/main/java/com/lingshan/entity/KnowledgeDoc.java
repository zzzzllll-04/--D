/**
 * 知识文档实体类
 * 映射 knowledge_doc 表，管理上传的景区讲解词、文史资料等知识文档
 */
package com.lingshan.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "knowledge_doc")
public class KnowledgeDoc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(length = 50)
    private String category;

    @Column(length = 200)
    private String fileName;

    @Column(length = 500)
    private String filePath;

    private Long fileSize;

    @Column(length = 20)
    private String fileType;

    /** 审核状态：已审核/待审核 */
    private Boolean reviewed;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
