package com.sportbet.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.user.domain.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {

    UserProfile selectByUserId(@Param("userId") Long userId);
}
