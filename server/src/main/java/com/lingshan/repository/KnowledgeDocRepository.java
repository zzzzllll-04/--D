/**
 * 知识文档数据访问层
 */
package com.lingshan.repository;

import com.lingshan.entity.KnowledgeDoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface KnowledgeDocRepository extends JpaRepository<KnowledgeDoc, Long> {

    /** 按分类查询文档 */
    List<KnowledgeDoc> findByCategory(String category);

    /** 关键词搜索文档 */
    @Query("SELECT d FROM KnowledgeDoc d WHERE d.title LIKE %:kw% OR d.content LIKE %:kw%")
    List<KnowledgeDoc> search(@Param("kw") String keyword);

    /** 获取所有不重复的文档分类 */
    @Query("SELECT DISTINCT d.category FROM KnowledgeDoc d WHERE d.category IS NOT NULL")
    List<String> findCategories();
}
