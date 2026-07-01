package com.sportbet.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.message.domain.entity.MessageEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<MessageEntity> {
}
