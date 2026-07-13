/**
 * 常见问答数据访问层
 * 提供对 common_qa 表的查询操作，支持分类筛选和关键词模糊搜索
 */
package com.lingshan.repository;

import com.lingshan.entity.CommonQA;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CommonQARepository extends JpaRepository<CommonQA, Long> {

    /** 按分类查询问答 */
    List<CommonQA> findByCategory(String category);

    /**
     * 关键词分词搜索问答
     * 将用户输入拆分为独立词元，分别进行模糊匹配
     */
    @Query("SELECT DISTINCT q FROM CommonQA q WHERE " +
           "q.question LIKE %:kw1% OR q.keywords LIKE %:kw1% OR " +
           "q.question LIKE %:kw2% OR q.keywords LIKE %:kw2% OR " +
           "q.question LIKE %:kw3% OR q.keywords LIKE %:kw3%")
    List<CommonQA> search(@Param("kw1") String kw1, @Param("kw2") String kw2, @Param("kw3") String kw3);

    /** 获取所有不重复的分类 */
    @Query("SELECT DISTINCT q.category FROM CommonQA q WHERE q.category IS NOT NULL")
    List<String> findCategories();
}
