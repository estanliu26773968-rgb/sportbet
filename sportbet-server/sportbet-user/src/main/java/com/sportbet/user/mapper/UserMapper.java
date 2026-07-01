package com.sportbet.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.user.domain.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    User selectByUsername(@Param("username") String username);

    User selectByPhone(@Param("phone") String phone);

    User selectByEmail(@Param("email") String email);

    User selectByInviteCode(@Param("inviteCode") String inviteCode);

    User selectByAccount(@Param("account") String account);
}
