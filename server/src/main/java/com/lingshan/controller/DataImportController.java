/**
 * 数据导入控制器
 * 支持批量导入景区数据和Excel文件解析导入功能
 */
package com.lingshan.controller;

import com.lingshan.service.DataImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@SuppressWarnings("unchecked")
public class DataImportController {

    private final DataImportService dataImportService;

    /** 批量导入景点数据 */
    @PostMapping("/import/spots")
    public Map<String, Object> importSpots(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> spots = (List<Map<String, Object>>) body.get("spots");
        return dataImportService.importSpots(spots);
    }

    /** 批量导入常见问答数据 */
    @PostMapping("/import/qa")
    public Map<String, Object> importQA(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> qaList = (List<Map<String, Object>>) body.get("qa");
        return dataImportService.importQA(qaList);
    }

    /** 从Excel文件导入数据 */
    @PostMapping("/import/excel")
    public Map<String, Object> importExcel(@RequestParam("file") MultipartFile file) {
        return dataImportService.importFromExcel(file);
    }
}
