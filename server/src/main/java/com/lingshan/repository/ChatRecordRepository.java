/**
 * 对话记录数据访问层
 */
package com.lingshan.repository;

import com.lingshan.entity.ChatRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ChatRecordRepository extends JpaRepository<ChatRecord, Long> {

    /** 按时间段查询对话记录 */
    @Query("SELECT c FROM ChatRecord c WHERE c.createTime BETWEEN :start AND :end ORDER BY c.createTime DESC")
    List<ChatRecord> findByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** 按会话ID查询对话记录 */
    List<ChatRecord> findBySessionIdOrderByCreateTimeAsc(String sessionId);

    /** 统计数据总量 */
    long countByCreateTimeBetween(LocalDateTime start, LocalDateTime end);

    /** 查询最新一条记录 */
    Optional<ChatRecord> findTopByOrderByCreateTimeDesc();
}
