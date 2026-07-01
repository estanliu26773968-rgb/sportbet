package com.sportbet.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.operation.domain.entity.UserActionLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserActionLogMapper extends BaseMapper<UserActionLog> {
}
