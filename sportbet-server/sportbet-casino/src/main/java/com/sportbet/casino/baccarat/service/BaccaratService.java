package com.sportbet.casino.baccarat.service;

import com.sportbet.casino.baccarat.dto.BaccaratBetDTO;
import com.sportbet.casino.baccarat.dto.BaccaratOrderQueryDTO;
import com.sportbet.casino.baccarat.vo.BaccaratBetCreateVO;
import com.sportbet.casino.baccarat.vo.BaccaratOrderVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoadmapVO;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;
import com.sportbet.casino.baccarat.vo.BaccaratTableVO;
import com.sportbet.common.result.PageResult;

import java.util.List;
import java.util.Map;

public interface BaccaratService {

    Map<String, Object> getOddsConfig();

    List<BaccaratTableVO> listTables();

    BaccaratRoundVO getCurrentRound(Long tableId);

    BaccaratRoadmapVO getRoadmap(Long tableId);

    BaccaratBetCreateVO placeBet(Long userId, String clientIp, BaccaratBetDTO request);

    PageResult<BaccaratOrderVO> listOrders(Long userId, BaccaratOrderQueryDTO query);

    BaccaratOrderVO getOrderDetail(Long userId, String orderNo);
}
