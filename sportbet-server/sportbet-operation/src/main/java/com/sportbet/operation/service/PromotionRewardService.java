package com.sportbet.operation.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.operation.domain.dto.PromotionRewardClaimDTO;
import com.sportbet.operation.domain.dto.PromotionRewardConfigSaveDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRecordQueryDTO;
import com.sportbet.operation.domain.vo.PromotionRewardConfigVO;
import com.sportbet.operation.domain.vo.PromotionRewardProgressVO;
import com.sportbet.operation.domain.vo.PromotionRewardRecordVO;

import java.util.List;

public interface PromotionRewardService {

    List<PromotionRewardConfigVO> listActiveConfigs(Long activityId);

    List<PromotionRewardConfigVO> listAllConfigs(Long activityId);

    PromotionRewardConfigVO saveConfig(PromotionRewardConfigSaveDTO dto);

    void deleteConfig(Long id);

    PromotionRewardProgressVO getUserProgress(Long userId, Long activityId);

    List<PromotionRewardProgressVO> listUserProgress(Long userId);

    List<PromotionRewardRecordVO> listUserClaimedRecords(Long userId, Long activityId);

    void claimReward(Long userId, PromotionRewardClaimDTO dto);

    PageResult<PromotionRewardRecordVO> listRecords(PromotionRewardRecordQueryDTO query);

    void approveRecord(Long id, Long operatorId, String operatorName);

    void rejectRecord(Long id, Long operatorId, String operatorName, String remark);

    int batchIssueRecords(List<Long> ids, Long operatorId, String operatorName);

    int autoIssueApprovedRecords();
}
