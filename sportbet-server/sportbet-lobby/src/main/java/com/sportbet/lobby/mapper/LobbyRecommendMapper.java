package com.sportbet.lobby.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lobby.domain.entity.LobbyRecommend;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LobbyRecommendMapper extends BaseMapper<LobbyRecommend> {

    List<LobbyRecommend> selectByType(@Param("recommendType") String recommendType);
}
