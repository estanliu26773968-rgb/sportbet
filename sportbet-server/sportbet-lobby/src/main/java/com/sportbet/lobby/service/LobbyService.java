package com.sportbet.lobby.service;

import com.sportbet.lobby.domain.vo.LobbyCategoryVO;
import com.sportbet.lobby.domain.vo.LobbyProviderVO;
import com.sportbet.lobby.domain.vo.LobbyRecommendVO;

import java.util.List;
import java.util.Map;

public interface LobbyService {

    List<LobbyCategoryVO> listCategories();

    List<LobbyProviderVO> listProviders(String categoryCode);

    Map<String, List<LobbyRecommendVO>> listRecommend();
}
