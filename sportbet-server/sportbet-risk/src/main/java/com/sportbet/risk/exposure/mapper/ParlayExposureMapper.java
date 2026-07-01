package com.sportbet.risk.exposure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.risk.exposure.domain.entity.ParlayExposureEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ParlayExposureMapper extends BaseMapper<ParlayExposureEntity> {

    @Select("SELECT * FROM parlay_exposure WHERE order_no = #{orderNo} LIMIT 1")
    ParlayExposureEntity selectByOrderNo(@Param("orderNo") String orderNo);

    @Update("""
            UPDATE parlay_exposure
            SET state = #{newState},
                version = version + 1,
                updated_at = NOW()
            WHERE id = #{id} AND state = #{oldState} AND version = #{version}
            """)
    int transitionState(@Param("id") Long id,
                        @Param("oldState") String oldState,
                        @Param("newState") String newState,
                        @Param("version") Integer version);
}
