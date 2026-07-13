/**
 * 服务统计数据访问层
 */
package com.lingshan.repository;

import com.lingshan.entity.ServiceStat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface ServiceStatRepository extends JpaRepository<ServiceStat, Long> {

    /** 按日期查询统计记录 */
    Optional<ServiceStat> findByStatDate(LocalDate date);

    /** 查询指定日期之后的所有统计 */
    java.util.List<ServiceStat> findByStatDateAfterOrderByStatDateAsc(LocalDate date);
}
