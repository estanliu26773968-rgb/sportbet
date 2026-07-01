package com.sportbet.lobby.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lobby.domain.entity.LobbyProvider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LobbyProviderMapper extends BaseMapper<LobbyProvider> {

    List<LobbyProvider> selectByCategory(@Param("categoryCode") String categoryCode);
}
