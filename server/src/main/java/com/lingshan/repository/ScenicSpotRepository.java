/**
 * 景区景点数据访问层
 */
package com.lingshan.repository;

import com.lingshan.entity.ScenicSpot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ScenicSpotRepository extends JpaRepository<ScenicSpot, Long> {

    /** 按分类查询景点 */
    List<ScenicSpot> findByCategory(String category);

    /** 按区域查询景点 */
    List<ScenicSpot> findByArea(String area);

    /**
     * 多字段关键词搜索景点
     * 在景点名称、描述、文化内涵、体验亮点中匹配
     */
    @Query("SELECT s FROM ScenicSpot s WHERE " +
           "s.name LIKE %:kw% OR s.description LIKE %:kw% OR " +
           "s.culture LIKE %:kw% OR s.experience LIKE %:kw%")
    List<ScenicSpot> search(@Param("kw") String keyword);

    /** 获取所有不重复的景点分类 */
    @Query("SELECT DISTINCT s.category FROM ScenicSpot s WHERE s.category IS NOT NULL")
    List<String> findCategories();
}
