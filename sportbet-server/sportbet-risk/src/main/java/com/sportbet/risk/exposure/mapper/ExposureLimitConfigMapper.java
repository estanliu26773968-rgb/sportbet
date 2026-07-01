package com.sportbet.risk.exposure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.risk.exposure.domain.entity.ExposureLimitConfigEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface ExposureLimitConfigMapper extends BaseMapper<ExposureLimitConfigEntity> {

    @Select("""
            SELECT max_exposure FROM exposure_limit_config
            WHERE tenant_id = #{tenantId} AND scope_type = #{scopeType}
              AND scope_key = #{scopeKey} AND enabled = 1
            LIMIT 1
            """)
    BigDecimal selectMaxExposure(@Param("tenantId") Long tenantId,
                                 @Param("scopeType") String scopeType,
                                 @Param("scopeKey") String scopeKey);
}
