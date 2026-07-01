package com.sportbet.operation.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.operation.domain.dto.PromotionRewardRiskQueryDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRiskRuleSaveDTO;
import com.sportbet.operation.domain.vo.PromotionRewardRiskRecordVO;
import com.sportbet.operation.domain.vo.PromotionRewardRiskRuleVO;

public interface PromotionRewardRiskService {

    PromotionRewardRiskRuleVO getRiskRule(Long activityId);

    PromotionRewardRiskRuleVO saveRiskRule(PromotionRewardRiskRuleSaveDTO dto);

    void checkBeforeClaim(Long userId, Long activityId);

    PageResult<PromotionRewardRiskRecordVO> listRiskRecords(PromotionRewardRiskQueryDTO query);

    void approveRisk(Long id, Long operatorId, String operatorName);

    void rejectRisk(Long id, Long operatorId, String operatorName, String remark);

    void blacklistRisk(Long id, Long operatorId, String operatorName, String remark);

    void scanActivityRisk(Long activityId);
}
