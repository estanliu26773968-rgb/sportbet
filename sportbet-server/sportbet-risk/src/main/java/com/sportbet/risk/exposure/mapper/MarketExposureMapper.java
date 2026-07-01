package com.sportbet.risk.exposure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.risk.exposure.domain.entity.MarketExposureEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface MarketExposureMapper extends BaseMapper<MarketExposureEntity> {

    @Update("""
            UPDATE market_exposure
            SET reserved_exposure = reserved_exposure + #{delta},
                version = version + 1,
                updated_at = NOW()
            WHERE id = #{id}
              AND version = #{version}
              AND (current_exposure + reserved_exposure + #{delta}) <= max_exposure
            """)
    int addReserved(@Param("id") Long id, @Param("delta") BigDecimal delta, @Param("version") Integer version);

    @Update("""
            UPDATE market_exposure
            SET reserved_exposure = reserved_exposure - #{delta},
                current_exposure = current_exposure + #{delta},
                version = version + 1,
                updated_at = NOW()
            WHERE id = #{id}
              AND version = #{version}
              AND reserved_exposure >= #{delta}
            """)
    int commitReserved(@Param("id") Long id, @Param("delta") BigDecimal delta, @Param("version") Integer version);

    @Update("""
            UPDATE market_exposure
            SET reserved_exposure = GREATEST(0, reserved_exposure - #{delta}),
                version = version + 1,
                updated_at = NOW()
            WHERE id = #{id} AND version = #{version}
            """)
    int releaseReserved(@Param("id") Long id, @Param("delta") BigDecimal delta, @Param("version") Integer version);

    @Update("""
            UPDATE market_exposure
            SET current_exposure = GREATEST(0, current_exposure - #{delta}),
                version = version + 1,
                updated_at = NOW()
            WHERE id = #{id} AND version = #{version}
            """)
    int releaseCurrent(@Param("id") Long id, @Param("delta") BigDecimal delta, @Param("version") Integer version);
}
