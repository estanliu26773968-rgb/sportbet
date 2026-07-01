package com.sportbet.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.admin.domain.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {
}
