package com.sportbet.risk.exposure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.risk.exposure.domain.entity.RiskReconcileDeadLetterEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RiskReconcileDeadLetterMapper extends BaseMapper<RiskReconcileDeadLetterEntity> {
}
