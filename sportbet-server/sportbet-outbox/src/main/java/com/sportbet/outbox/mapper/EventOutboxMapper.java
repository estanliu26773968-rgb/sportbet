package com.sportbet.outbox.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.outbox.domain.entity.EventOutboxEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface EventOutboxMapper extends BaseMapper<EventOutboxEntity> {
}
