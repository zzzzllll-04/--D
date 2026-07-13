/**
 * 管理后台 - 数据大屏控制器
 * 提供运营数据统计、服务数据分析报告等管理功能
 */
package com.lingshan.controller;

import com.lingshan.service.DashboardService;
import com.lingshan.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final DashboardService dashboardService;
    private final ReportService reportService;

    /**
     * 获取数据大屏全量数据
     * 包含服务人次、满意度、热门问答、情感趋势等核心指标
     */
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return dashboardService.getDashboardData();
    }

    /**
     * 生成游客感受度分析报告
     * 默认分析最近7天数据
     */
    @GetMapping("/report")
    public Map<String, Object> report(
            @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().minusDays(7).toString()}") String startDate,
            @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().toString()}") String endDate) {
        return reportService.generateReport(startDate, endDate);
    }
}
