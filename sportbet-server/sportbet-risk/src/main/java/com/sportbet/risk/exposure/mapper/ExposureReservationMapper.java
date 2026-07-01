package com.sportbet.risk.exposure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.risk.exposure.domain.entity.ExposureReservationEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ExposureReservationMapper extends BaseMapper<ExposureReservationEntity> {

    @Select("SELECT * FROM exposure_reservation WHERE user_id = #{userId} AND idempotent_key = #{idempotentKey} LIMIT 1")
    ExposureReservationEntity selectByUserAndIdempotent(@Param("userId") Long userId,
                                                        @Param("idempotentKey") String idempotentKey);

    @Select("SELECT * FROM exposure_reservation WHERE reservation_no = #{reservationNo} LIMIT 1")
    ExposureReservationEntity selectByReservationNo(@Param("reservationNo") String reservationNo);

    @Select("SELECT * FROM exposure_reservation WHERE biz_order_no = #{bizOrderNo} LIMIT 1")
    ExposureReservationEntity selectByBizOrderNo(@Param("bizOrderNo") String bizOrderNo);

    @Update("""
            UPDATE exposure_reservation
            SET state = #{newState},
                commit_at = CASE WHEN #{newState} = 'COMMITTED' THEN NOW() ELSE commit_at END,
                release_at = CASE WHEN #{newState} IN ('RELEASED', 'SETTLED') THEN NOW() ELSE release_at END,
                release_reason = #{reason},
                version = version + 1,
                updated_at = NOW()
            WHERE id = #{id} AND state = #{oldState} AND version = #{version}
            """)
    int transitionState(@Param("id") Long id,
                        @Param("oldState") String oldState,
                        @Param("newState") String newState,
                        @Param("reason") String reason,
                        @Param("version") Integer version);

    @Select("""
            SELECT * FROM exposure_reservation
            WHERE state = 'RESERVED'
              AND created_at < DATE_SUB(NOW(), INTERVAL 5 MINUTE)
            ORDER BY created_at ASC
            LIMIT #{limit}
            """)
    java.util.List<ExposureReservationEntity> selectExpiredReserved(@Param("limit") int limit);
}
