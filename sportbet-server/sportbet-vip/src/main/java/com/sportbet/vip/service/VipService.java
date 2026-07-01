package com.sportbet.vip.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.vip.domain.dto.VipGrowthConfigSaveDTO;
import com.sportbet.vip.domain.dto.VipLevelSaveDTO;
import com.sportbet.vip.domain.dto.VipPageQueryDTO;
import com.sportbet.vip.domain.dto.VipRewardQueryDTO;
import com.sportbet.vip.domain.dto.VipRiskQueryDTO;
import com.sportbet.vip.domain.vo.VipCenterVO;
import com.sportbet.vip.domain.vo.VipGrowthConfigVO;
import com.sportbet.vip.domain.vo.VipGrowthRecordVO;
import com.sportbet.vip.domain.vo.VipInfoVO;
import com.sportbet.vip.domain.vo.VipLevelDetailVO;
import com.sportbet.vip.domain.vo.VipLevelVO;
import com.sportbet.vip.domain.vo.VipRewardRecordVO;
import com.sportbet.vip.domain.vo.VipRiskRecordVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface VipService {

    VipCenterVO getCenter(Long userId);

    VipInfoVO getInfo(Long userId);

    List<VipLevelDetailVO> listLevelDetails();

    PageResult<VipGrowthRecordVO> listUserGrowthRecords(Long userId, VipPageQueryDTO query);

    PageResult<VipRewardRecordVO> listUserRewardRecords(Long userId, VipPageQueryDTO query);

    PageResult<VipRewardRecordVO> listUserRebateRecords(Long userId, VipPageQueryDTO query);

    void claimReward(Long userId, Long recordId);

    void receiveReward(Long userId, Long recordId);

    void applyValidBetGrowth(Long userId, BigDecimal validAmount, String sourceType, String orderNo, LocalDate statDate);

    List<VipLevelVO> listLevels();

    VipLevelVO saveLevel(VipLevelSaveDTO dto);

    void deleteLevel(Long id);

    List<VipGrowthConfigVO> listGrowthConfigs();

    VipGrowthConfigVO saveGrowthConfig(VipGrowthConfigSaveDTO dto);

    PageResult<VipRewardRecordVO> listRewardRecords(VipRewardQueryDTO query);

    void issueReward(Long recordId, Long operatorId, String operatorName);

    void rejectReward(Long recordId, String remark);

    int autoIssuePending();

    PageResult<VipRiskRecordVO> listRiskRecords(VipRiskQueryDTO query);

    void reviewRisk(Long riskId, boolean approved, Long auditorId, String auditorName, String remark);

    int runDailyGrowth(LocalDate statDate);

    int runDailyRebate(LocalDate statDate);

    int runRetentionDowngrade();

    int generateWeeklyRewards();

    int generateMonthlyRewards();

    int generateBirthdayRewards();

    int scanRisk();
}
