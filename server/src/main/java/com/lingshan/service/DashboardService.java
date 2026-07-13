/**
 * 数据大屏可视化服务
 * 提供运营数据统计、热门问答排行、满意度趋势等核心指标
 * 支持实时数据更新和定时统计
 */
package com.lingshan.service;

import com.lingshan.entity.*;
import com.lingshan.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ChatRecordRepository chatRecordRepository;
    private final ServiceStatRepository serviceStatRepository;
    private final CommonQARepository commonQARepository;
    private final ScenicSpotRepository scenicSpotRepository;

    /**
     * 获取数据大屏全量数据
     * 包含：今日/本周服务人次、满意度、热门问答排行、情感趋势等
     */
    public Map<String, Object> getDashboardData() {
        Map<String, Object> data = new LinkedHashMap<>();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        data.put("today", LocalDate.now().toString());
        data.put("todayVisits", getTodayVisits(todayStart));
        data.put("weekVisits", getWeekVisits());
        data.put("todayChats", getTodayChats(todayStart));
        data.put("satisfaction", calculateSatisfaction(todayStart));
        data.put("hotQuestions", getHotQuestions(todayStart));
        data.put("sentimentTrend", getSentimentTrend());
        data.put("serviceStats", getServiceStats());

        return data;
    }

    /** 今日服务人次统计 */
    private Map<String, Object> getTodayVisits(LocalDateTime start) {
        List<ChatRecord> records = chatRecordRepository.findByTimeRange(start, LocalDateTime.now());
        Map<String, Object> visits = new LinkedHashMap<>();
        visits.put("count", records.size());
        visits.put("label", "今日服务人次");
        return visits;
    }

    /** 本周服务人次统计 */
    private Map<String, Object> getWeekVisits() {
        LocalDateTime weekStart = LocalDate.now().minusDays(7).atStartOfDay();
        List<ChatRecord> records = chatRecordRepository.findByTimeRange(weekStart, LocalDateTime.now());
        Map<String, Object> wv = new LinkedHashMap<>();
        wv.put("count", records.size());
        wv.put("label", "本周服务人次");
        return wv;
    }

    /** 今日交互统计（文本/语音分别统计） */
    private Map<String, Object> getTodayChats(LocalDateTime start) {
        List<ChatRecord> records = chatRecordRepository.findByTimeRange(start, LocalDateTime.now());
        long voiceCount = records.stream().filter(r -> "voice".equals(r.getMessageType())).count();
        Map<String, Object> chats = new LinkedHashMap<>();
        chats.put("total", records.size());
        chats.put("voiceCount", voiceCount);
        chats.put("textCount", records.size() - voiceCount);
        chats.put("label", "今日交互统计");
        return chats;
    }

    /** 游客满意度计算 */
    private Map<String, Object> calculateSatisfaction(LocalDateTime start) {
        List<ChatRecord> records = chatRecordRepository.findByTimeRange(start, LocalDateTime.now());
        long positive = records.stream().filter(r -> "positive".equals(r.getSentiment())).count();
        long total = Math.max(records.size(), 1);

        Map<String, Object> sat = new LinkedHashMap<>();
        sat.put("rate", Math.round(positive * 100.0 / total));
        sat.put("label", "游客满意度");
        return sat;
    }

    /** 热门问答关注度排行（TOP 10） */
    private List<Map<String, Object>> getHotQuestions(LocalDateTime start) {
        List<ChatRecord> records = chatRecordRepository.findByTimeRange(start, LocalDateTime.now());
        Map<String, Long> topicCount = records.stream()
                .filter(r -> r.getTopics() != null && !r.getTopics().isEmpty())
                .flatMap(r -> Arrays.stream(r.getTopics().split(",")))
                .filter(t -> !t.isEmpty())
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));

        return topicCount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("topic", e.getKey());
                    item.put("count", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /** 近7天情感趋势数据 */
    private List<Map<String, Object>> getSentimentTrend() {
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

            List<ChatRecord> dayRecords = chatRecordRepository.findByTimeRange(dayStart, dayEnd);
            long count = dayRecords.size();
            long satisfied = dayRecords.stream().filter(r -> "positive".equals(r.getSentiment())).count();
            int rate = count > 0 ? (int) (satisfied * 100 / count) : 0;

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", date.toString());
            point.put("count", count);
            point.put("satisfaction", rate);
            trend.add(point);
        }
        return trend;
    }

    /** 服务统计数据汇总 */
    private Map<String, Object> getServiceStats() {
        List<ServiceStat> stats = serviceStatRepository
                .findByStatDateAfterOrderByStatDateAsc(LocalDate.now().minusDays(30));
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalSpots", scenicSpotRepository.count());
        summary.put("totalQA", commonQARepository.count());
        summary.put("totalRecords", chatRecordRepository.count());
        summary.put("recentStats", stats);
        return summary;
    }
}
