package com.sportbet.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.agent.domain.entity.CommissionRecord;
import org.apache.ibatis.annotations.Param;

public interface CommissionRecordMapper extends BaseMapper<CommissionRecord> {

    CommissionRecord selectByCommissionNo(@Param("commissionNo") String commissionNo);

    CommissionRecord selectBySourceAndAgent(@Param("sourceOrderNo") String sourceOrderNo,
                                            @Param("agentId") Long agentId);
}
