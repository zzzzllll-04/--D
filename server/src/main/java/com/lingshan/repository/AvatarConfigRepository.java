/**
 * 数字人形象配置数据访问层
 */
package com.lingshan.repository;

import com.lingshan.entity.AvatarConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AvatarConfigRepository extends JpaRepository<AvatarConfig, Long> {

    /** 查询当前激活的形象配置 */
    Optional<AvatarConfig> findByActiveTrue();

    /** 按名称查询 */
    Optional<AvatarConfig> findByName(String name);
}
