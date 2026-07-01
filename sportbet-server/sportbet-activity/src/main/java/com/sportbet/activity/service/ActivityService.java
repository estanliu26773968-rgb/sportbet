package com.sportbet.activity.service;

import com.sportbet.activity.domain.dto.ClaimRewardDTO;
import com.sportbet.activity.domain.dto.RewardQueryDTO;
import com.sportbet.activity.domain.dto.SignupDTO;
import com.sportbet.activity.domain.dto.TurnoverQueryDTO;
import com.sportbet.activity.domain.enums.TurnoverSource;
import com.sportbet.activity.domain.vo.ActivityVO;
import com.sportbet.activity.domain.vo.CheckInHistoryVO;
import com.sportbet.activity.domain.vo.CheckInVO;
import com.sportbet.activity.domain.vo.RewardVO;
import com.sportbet.activity.domain.vo.SignupVO;
import com.sportbet.activity.domain.vo.TurnoverVO;
import com.sportbet.activity.domain.vo.WithdrawCheckVO;
import com.sportbet.common.result.PageResult;

import java.math.BigDecimal;
import java.util.List;

public interface ActivityService {

    List<ActivityVO> listActivities(Long userId);

    SignupVO signup(Long userId, SignupDTO request);

    CheckInVO checkIn(Long userId);

    List<CheckInHistoryVO> checkInHistory(Long userId);

    TurnoverVO getTurnover(Long userId, TurnoverQueryDTO query);

    RewardVO claimReward(Long userId, ClaimRewardDTO request);

    PageResult<RewardVO> rewardHistory(Long userId, RewardQueryDTO query);

    WithdrawCheckVO withdrawCheck(Long userId);

    void processPaymentSuccess(Long userId, String orderNo, BigDecimal amount);

    void processBetTurnover(Long userId, TurnoverSource source, BigDecimal amount, String bizRef);

    void settleReward(String rewardNo);

    void compensateReward(String rewardNo);
}
