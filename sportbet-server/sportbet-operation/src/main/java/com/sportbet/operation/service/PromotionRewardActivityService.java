package com.sportbet.operation.service;

import com.sportbet.operation.domain.dto.PromotionRewardActivitySaveDTO;
import com.sportbet.operation.domain.vo.PromotionRewardActivityVO;
import com.sportbet.operation.domain.vo.PromotionRewardStatsVO;

import java.util.List;

public interface PromotionRewardActivityService {

    List<PromotionRewardActivityVO> listAllActivities();

    List<PromotionRewardActivityVO> listActiveActivities();

    PromotionRewardActivityVO getActivityDetail(Long id);

    PromotionRewardActivityVO saveActivity(PromotionRewardActivitySaveDTO dto);

    void deleteActivity(Long id);

    List<PromotionRewardStatsVO> listActivityStats();
}
