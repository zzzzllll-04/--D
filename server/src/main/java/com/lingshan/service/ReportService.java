/**
 * 游客感受度分析报告服务
 * 对游客交互数据进行多维度分析，生成情感分析、话题分布、时段分布报告
 * 并提供针对性的服务优化建议
 */
package com.lingshan.service;

import com.lingshan.entity.ChatRecord;
import com.lingshan.repository.ChatRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ChatRecordRepository chatRecordRepository;

    /**
     * 生成指定时间段的游客感受度分析报告
     *
     * @param startDate 报告起始日期（格式：YYYY-MM-DD）
     * @param endDate   报告结束日期（格式：YYYY-MM-DD）
     * @return 包含情感分析、话题分布、时段分布、优化建议的完整报告
     */
    public Map<String, Object> generateReport(String startDate, String endDate) {
        LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
        LocalDateTime end = LocalDate.parse(endDate).plusDays(1).atStartOfDay();

        List<ChatRecord> records = chatRecordRepository.findByTimeRange(start, end);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("period", Map.of("start", startDate, "end", endDate));
        report.put("totalInteractions", records.size());
        report.put("sentimentAnalysis", analyzeSentiment(records));
        report.put("topicAnalysis", analyzeTopics(records));
        report.put("timeDistribution", analyzeTimeDistribution(records));
        report.put("recommendations", generateRecommendations(records));
        report.put("generatedAt", LocalDateTime.now().toString());

        return report;
    }

    /**
     * 情感分析：统计积极/中性/消极的比例
     */
    private Map<String, Object> analyzeSentiment(List<ChatRecord> records) {
        long positive = records.stream().filter(r -> "positive".equals(r.getSentiment())).count();
        long neutral = records.stream().filter(r -> "neutral".equals(r.getSentiment())).count();
        long negative = records.stream().filter(r -> "negative".equals(r.getSentiment())).count();
        long total = Math.max(records.size(), 1);

        Map<String, Object> sentiment = new LinkedHashMap<>();
        sentiment.put("positive", Math.round(positive * 100.0 / total));
        sentiment.put("neutral", Math.round(neutral * 100.0 / total));
        sentiment.put("negative", Math.round(negative * 100.0 / total));
        return sentiment;
    }

    /**
     * 话题关注度分布分析
     * 统计游客最关注的话题类别及各自的占比
     */
    private List<Map<String, Object>> analyzeTopics(List<ChatRecord> records) {
        Map<String, Long> topicCount = records.stream()
                .filter(r -> r.getTopics() != null && !r.getTopics().isEmpty())
                .flatMap(r -> Arrays.stream(r.getTopics().split(",")))
                .filter(t -> !t.isEmpty())
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));

        return topicCount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", e.getKey());
                    item.put("value", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * 时段分布分析
     * 分析游客交互行为在上午/下午/晚上的分布情况
     */
    private Map<String, Long> analyzeTimeDistribution(List<ChatRecord> records) {
        Map<String, Long> dist = new LinkedHashMap<>();
        dist.put("morning", 0L);
        dist.put("afternoon", 0L);
        dist.put("evening", 0L);

        for (ChatRecord r : records) {
            if (r.getCreateTime() == null) continue;
            int hour = r.getCreateTime().getHour();
            if (hour < 12) dist.merge("morning", 1L, Long::sum);
            else if (hour < 18) dist.merge("afternoon", 1L, Long::sum);
            else dist.merge("evening", 1L, Long::sum);
        }
        return dist;
    }

    /**
     * 基于数据分析生成服务优化建议
     * 根据话题关注度和情感倾向给出针对性的改进建议
     */
    private List<String> generateRecommendations(List<ChatRecord> records) {
        List<String> recs = new ArrayList<>();
        Map<String, Long> topicCount = records.stream()
                .filter(r -> r.getTopics() != null && !r.getTopics().isEmpty())
                .flatMap(r -> Arrays.stream(r.getTopics().split(",")))
                .filter(t -> !t.isEmpty())
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));

        if (topicCount.containsKey("票务")) {
            recs.add("游客对票务信息关注度较高，建议在入口处增加购票说明和价格公示");
        }
        if (topicCount.containsKey("路线")) {
            recs.add("游客对游览路线有较高需求，建议优化路线指引标识和导览图布设");
        }
        if (topicCount.containsKey("交通")) {
            recs.add("交通相关咨询较多，建议在公众号增加详细交通攻略");
        }
        if (topicCount.containsKey("演出")) {
            recs.add("演艺信息关注度高，建议增加演出预告推送功能");
        }

        long negative = records.stream().filter(r -> "negative".equals(r.getSentiment())).count();
        if (negative > records.size() * 0.1) {
            recs.add("负面情绪占比偏高，建议加强员工服务质量培训并优化系统响应速度");
        }

        if (recs.isEmpty()) {
            recs.add("当前服务质量良好，建议持续关注热门话题变化趋势");
        }

        return recs;
    }
}
