/**
 * 数据导入服务
 * 负责将示范景区公开资料包中的数据清洗、结构化后导入数据库
 * 支持Excel、Word、JSON等多种格式的数据源
 */
package com.lingshan.service;

import com.lingshan.entity.CommonQA;
import com.lingshan.entity.ScenicSpot;
import com.lingshan.repository.CommonQARepository;
import com.lingshan.repository.ScenicSpotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataImportService {

    private final ScenicSpotRepository scenicSpotRepository;
    private final CommonQARepository commonQARepository;

    /**
     * 导入景点数据（JSON格式）
     * 接收前台传递的景点JSON数据并批量写入数据库
     */
    public Map<String, Object> importSpots(List<Map<String, Object>> spots) {
        int imported = 0;
        for (Map<String, Object> item : spots) {
            try {
                ScenicSpot spot = new ScenicSpot();
                spot.setArea((String) item.get("area"));
                spot.setCode((String) item.get("code"));
                spot.setName((String) item.get("name"));
                spot.setLocation((String) item.get("location"));
                spot.setFeature((String) item.get("feature"));
                spot.setFunction((String) item.get("function"));
                spot.setCulture((String) item.get("culture"));
                spot.setDescription((String) item.get("description"));
                spot.setExperience((String) item.get("experience"));
                spot.setNotice((String) item.get("notice"));
                spot.setPolicy((String) item.get("policy"));
                spot.setCategory((String) item.get("category"));
                spot.setSortOrder(0);
                spot.setCreateTime(LocalDateTime.now());
                spot.setUpdateTime(LocalDateTime.now());
                scenicSpotRepository.save(spot);
                imported++;
            } catch (Exception e) {
                log.warn("导入景点失败: {}", e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "导入完成");
        result.put("total", spots.size());
        result.put("imported", imported);
        return result;
    }

    /**
     * 导入常见问答数据（JSON格式）
     */
    public Map<String, Object> importQA(List<Map<String, Object>> qaList) {
        int imported = 0;
        for (Map<String, Object> item : qaList) {
            try {
                CommonQA qa = new CommonQA();
                qa.setQuestion((String) item.get("question"));
                qa.setAnswer((String) item.get("answer"));
                qa.setCategory((String) item.get("category"));
                qa.setKeywords((String) item.get("keywords"));
                qa.setViewCount(0);
                qa.setHelpfulCount(0);
                qa.setCreateTime(LocalDateTime.now());
                qa.setUpdateTime(LocalDateTime.now());
                commonQARepository.save(qa);
                imported++;
            } catch (Exception e) {
                log.warn("导入问答失败: {}", e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "导入完成");
        result.put("total", qaList.size());
        result.put("imported", imported);
        return result;
    }

    /**
     * 从Excel文件导入景区数据
     * 解析Excel中的行为分析数据并存入数据库
     */
    public Map<String, Object> importFromExcel(MultipartFile file) {
        int imported = 0;
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                try {
                    if (row.getRowNum() == 0) continue; // 跳过表头
                    String question = getCellValue(row.getCell(0));
                    String answer = getCellValue(row.getCell(1));
                    if (question.isEmpty() || answer.isEmpty()) continue;

                    CommonQA qa = new CommonQA();
                    qa.setQuestion(question);
                    qa.setAnswer(answer);
                    qa.setCategory("数据分析");
                    qa.setCreateTime(LocalDateTime.now());
                    qa.setUpdateTime(LocalDateTime.now());
                    commonQARepository.save(qa);
                    imported++;
                } catch (Exception e) {
                    log.warn("Excel行导入失败: row={}, error={}", row.getRowNum(), e.getMessage());
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Excel文件解析失败: " + e.getMessage(), e);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Excel导入完成");
        result.put("imported", imported);
        return result;
    }

    /** 辅助方法：获取Excel单元格的字符串值 */
    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
    }
}
