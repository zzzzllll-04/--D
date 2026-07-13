/**
 * 知识库管理控制器
 * 提供知识文档和常见问答的CRUD管理功能
 */
package com.lingshan.controller;

import com.lingshan.entity.CommonQA;
import com.lingshan.entity.KnowledgeDoc;
import com.lingshan.repository.CommonQARepository;
import com.lingshan.service.KnowledgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;
    private final CommonQARepository commonQARepository;

    // ========== 知识文档管理 ==========

    /** 获取知识文档列表，支持按分类筛选 */
    @GetMapping
    public List<KnowledgeDoc> list(@RequestParam(required = false) String category) {
        if (category != null && !category.isEmpty()) {
            return knowledgeService.getDocsByCategory(category);
        }
        return knowledgeService.getAllDocs();
    }

    /** 获取单个知识文档详情 */
    @GetMapping("/{id}")
    public KnowledgeDoc getDetail(@PathVariable Long id) {
        return knowledgeService.getDocById(id);
    }

    /** 上传知识文档（支持docx、pdf、txt、md格式） */
    @PostMapping("/upload")
    public Map<String, String> upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam(required = false) String title,
                                       @RequestParam(required = false) String category) {
        System.err.println("[Upload] 收到文件: " + (file != null ? file.getOriginalFilename() : "null"));
        System.err.println("[Upload] 大小: " + (file != null ? file.getSize() : 0));
        try {
            return knowledgeService.uploadDoc(file, title, category);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    /** 更新知识文档内容 */
    @PutMapping("/{id}")
    public KnowledgeDoc updateDoc(@PathVariable Long id,
                                   @RequestBody Map<String, String> body) {
        return knowledgeService.updateDocContent(id,
                body.get("title"), body.get("content"), body.get("category"));
    }

    /** 删除知识文档 */
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        knowledgeService.deleteDoc(id);
        return Map.of("message", "删除成功");
    }

    /** 获取文档分类列表 */
    @GetMapping("/categories")
    public List<String> categories() {
        return knowledgeService.getCategories();
    }

    // ========== 常见问答管理 ==========

    /** 获取所有常见问答 */
    @GetMapping("/qa")
    public List<CommonQA> listQA() {
        return commonQARepository.findAll();
    }

    /** 新增常见问答 */
    @PostMapping("/qa")
    public CommonQA createQA(@RequestBody CommonQA qa) {
        qa.setViewCount(0);
        qa.setHelpfulCount(0);
        qa.setCreateTime(LocalDateTime.now());
        qa.setUpdateTime(LocalDateTime.now());
        return commonQARepository.save(qa);
    }

    /** 更新常见问答 */
    @PutMapping("/qa/{id}")
    public CommonQA updateQA(@PathVariable Long id, @RequestBody CommonQA updated) {
        CommonQA qa = commonQARepository.findById(id)
                .orElseThrow(() -> new RuntimeException("问答不存在"));
        if (updated.getQuestion() != null) qa.setQuestion(updated.getQuestion());
        if (updated.getAnswer() != null) qa.setAnswer(updated.getAnswer());
        if (updated.getCategory() != null) qa.setCategory(updated.getCategory());
        if (updated.getKeywords() != null) qa.setKeywords(updated.getKeywords());
        qa.setUpdateTime(LocalDateTime.now());
        return commonQARepository.save(qa);
    }

    /** 删除常见问答 */
    @DeleteMapping("/qa/{id}")
    public Map<String, String> deleteQA(@PathVariable Long id) {
        commonQARepository.deleteById(id);
        return Map.of("message", "删除成功");
    }
}
