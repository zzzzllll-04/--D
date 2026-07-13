/**
 * 对话记录实体类
 * 映射 chat_record 表，记录游客与数字人的完整交互历史
 * 用于游客感受度分析和数据统计
 */
package com.lingshan.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "chat_record", indexes = {
    @Index(columnList = "sessionId"),
    @Index(columnList = "createTime"),
    @Index(columnList = "sentiment")
})
public class ChatRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String sessionId;

    @Column(columnDefinition = "TEXT")
    private String userMessage;

    @Column(columnDefinition = "TEXT")
    private String aiMessage;

    @Column(length = 10)
    private String messageType;

    @Column(length = 500)
    private String audioUrl;

    @Column(length = 20)
    private String sentiment;

    @Column(length = 200)
    private String topics;

    /** 响应延迟，单位毫秒 */
    private Long latencyMs;

    private LocalDateTime createTime;
}
