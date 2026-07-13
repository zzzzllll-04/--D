/**
 * 知识文档管理服务
 * 负责景区讲解词、文史资料等知识文档的上传、更新、删除和审核管理
 */
package com.lingshan.service;

import com.lingshan.entity.KnowledgeDoc;
import com.lingshan.repository.KnowledgeDocRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final KnowledgeDocRepository knowledgeDocRepository;
    /** 统一上传目录 — 使用项目内目录避免Windows权限问题 */
    private final String uploadDir = "d:/实验D/uploads";

    /**
     * 获取所有知识文档列表
     */
    public List<KnowledgeDoc> getAllDocs() {
        return knowledgeDocRepository.findAll();
    }

    /**
     * 按分类获取知识文档
     */
    public List<KnowledgeDoc> getDocsByCategory(String category) {
        return knowledgeDocRepository.findByCategory(category);
    }

    /**
     * 获取单个文档详情
     */
    public KnowledgeDoc getDocById(Long id) {
        return knowledgeDocRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("文档不存在"));
    }

    /**
     * 上传知识文档
     * 支持docx、pdf、txt等格式，自动解析docx文件内容存入数据库
     * 文件存储至 D:/uploads/knowledge/ 目录
     */
    public Map<String, String> uploadDoc(MultipartFile file, String title, String category) {
        try {
            String originalName = file.getOriginalFilename();
            if (originalName == null || originalName.isEmpty()) {
                originalName = "unknown.dat";
            }

            File dir = new File(uploadDir, "knowledge");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new RuntimeException("无法创建上传目录: " + dir.getAbsolutePath());
            }

            String storedName = UUID.randomUUID().toString().substring(0, 8) + "_" + originalName;
            File dest = new File(dir, storedName);
            file.transferTo(dest);

            KnowledgeDoc doc = new KnowledgeDoc();
            doc.setTitle(title != null && !title.isEmpty() ? title : originalName);
            doc.setCategory(category != null && !category.isEmpty() ? category : "general");
            doc.setFileName(originalName);
            doc.setFilePath(dest.getAbsolutePath());
            doc.setFileSize(file.getSize());
            doc.setFileType(getFileExtension(originalName));
            doc.setReviewed(false);
            doc.setCreateTime(LocalDateTime.now());
            doc.setUpdateTime(LocalDateTime.now());

            // 如果是docx文件，尝试解析文本内容
            if (originalName.toLowerCase().endsWith(".docx")) {
                try {
                    String content = extractDocxContent(dest.getAbsolutePath());
                    doc.setContent(content);
                } catch (Exception e) {
                    doc.setContent("【文档内容需手动录入】");
                }
            } else if (originalName.toLowerCase().endsWith(".txt")) {
                try {
                    doc.setContent(new String(java.nio.file.Files.readAllBytes(dest.toPath()), java.nio.charset.StandardCharsets.UTF_8));
                } catch (Exception e) {
                    doc.setContent("【文档内容需手动录入】");
                }
            }

            knowledgeDocRepository.save(doc);

            Map<String, String> result = new LinkedHashMap<>();
            result.put("message", "上传成功");
            result.put("fileId", String.valueOf(doc.getId()));
            result.put("fileName", originalName);
            return result;
        } catch (Exception e) {
            throw new RuntimeException("文档上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * 更新文档内容和标题
     */
    public KnowledgeDoc updateDocContent(Long id, String title, String content, String category) {
        KnowledgeDoc doc = getDocById(id);
        if (title != null) doc.setTitle(title);
        if (content != null) doc.setContent(content);
        if (category != null) doc.setCategory(category);
        doc.setUpdateTime(LocalDateTime.now());
        return knowledgeDocRepository.save(doc);
    }

    /**
     * 删除知识文档
     */
    public void deleteDoc(Long id) {
        KnowledgeDoc doc = getDocById(id);
        // 尝试删除物理文件
        if (doc.getFilePath() != null) {
            try { Files.deleteIfExists(Path.of(doc.getFilePath())); } catch (IOException ignored) {}
        }
        knowledgeDocRepository.deleteById(id);
    }

    /**
     * 获取所有文档分类
     */
    public List<String> getCategories() {
        return knowledgeDocRepository.findCategories();
    }

    /**
     * 提取docx文件中的文本内容
     */
    private String extractDocxContent(String filePath) throws Exception {
        try (FileInputStream fis = new FileInputStream(filePath);
             XWPFDocument document = new XWPFDocument(fis)) {
            StringBuilder sb = new StringBuilder();
            document.getParagraphs().forEach(p -> {
                String text = p.getText();
                if (text != null && !text.trim().isEmpty()) {
                    sb.append(text).append("\n");
                }
            });
            return sb.toString();
        }
    }

    /** 获取文件扩展名 */
    private String getFileExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(dot + 1).toLowerCase() : "";
    }
}
