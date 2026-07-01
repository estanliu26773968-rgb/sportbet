package com.sportbet.operation.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.operation.domain.dto.AccountChangeQueryDTO;
import com.sportbet.operation.domain.dto.ReferralRewardQueryDTO;
import com.sportbet.operation.domain.dto.RewardIssueQueryDTO;
import com.sportbet.operation.domain.dto.ThirdGameBetQueryDTO;
import com.sportbet.operation.domain.dto.UserActionQueryDTO;
import com.sportbet.operation.domain.vo.AccountChangeLogVO;
import com.sportbet.operation.domain.vo.ReferralRewardVO;
import com.sportbet.operation.domain.vo.RewardIssueVO;
import com.sportbet.operation.domain.vo.ThirdGameBetPageVO;
import com.sportbet.operation.domain.vo.UserActionLogVO;

import java.util.List;

public interface OperationAdminService {

    PageResult<AccountChangeLogVO> listAccountChanges(AccountChangeQueryDTO query);

    byte[] exportAccountChanges(AccountChangeQueryDTO query);

    PageResult<UserActionLogVO> listUserActions(UserActionQueryDTO query);

    ThirdGameBetPageVO listThirdGameBets(ThirdGameBetQueryDTO query);

    byte[] exportThirdGameBets(ThirdGameBetQueryDTO query, String format);

    PageResult<ReferralRewardVO> listReferralRewards(ReferralRewardQueryDTO query);

    int generateReferralList(String statMonth, Long operatorId, String operatorName);

    void auditReferralApprove(Long id, Long operatorId, String operatorName);

    void auditReferralReject(Long id, Long operatorId, String operatorName, String remark);

    int batchIssueReferralRewards(List<Long> ids, Long operatorId, String operatorName);

    byte[] exportReferralRewards(ReferralRewardQueryDTO query);

    PageResult<RewardIssueVO> listRewardIssues(RewardIssueQueryDTO query);
}
