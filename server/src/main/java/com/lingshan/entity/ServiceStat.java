/**
 * 服务统计实体类
 * 映射 service_stat 表，按日汇总服务运营数据，支持数据大屏和趋势分析
 */
package com.lingshan.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "service_stat")
public class ServiceStat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private LocalDate statDate;

    private Integer totalVisits;

    private Integer chatCount;

    private Integer voiceCount;

    private Double avgResponseTime;

    private Integer satisfiedCount;

    private Integer neutralCount;

    private Integer unsatisfiedCount;

    @Column(length = 1000)
    private String hotQuestions;

    @Column(length = 500)
    private String sentimentTrend;

    private LocalDateTime createTime;
}
