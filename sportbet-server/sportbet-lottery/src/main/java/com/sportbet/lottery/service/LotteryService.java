package com.sportbet.lottery.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.lottery.domain.dto.BetDTO;
import com.sportbet.lottery.domain.dto.ChaseCancelDTO;
import com.sportbet.lottery.domain.dto.ChaseDTO;
import com.sportbet.lottery.domain.dto.OrderQueryDTO;
import com.sportbet.lottery.domain.dto.ResultCallbackDTO;
import com.sportbet.lottery.domain.vo.BetCreateVO;
import com.sportbet.lottery.domain.vo.ChaseCreateVO;
import com.sportbet.lottery.domain.vo.IssueVO;
import com.sportbet.lottery.domain.vo.OrderDetailVO;
import com.sportbet.lottery.domain.vo.OrderVO;
import com.sportbet.lottery.domain.vo.ResultCallbackVO;

public interface LotteryService {

    IssueVO getCurrentIssue(String lotteryType);

    BetCreateVO placeBet(Long userId, String clientIp, BetDTO request);

    ChaseCreateVO placeChase(Long userId, String clientIp, ChaseDTO request);

    void cancelChase(Long userId, ChaseCancelDTO request);

    PageResult<OrderVO> listOrders(Long userId, OrderQueryDTO query);

    OrderDetailVO getOrderDetail(Long userId, String orderNo);

    ResultCallbackVO handleResultCallback(ResultCallbackDTO request);

    void settleByIssue(String issueNo, String drawNumbers, String callbackId);

    void processChaseNextPeriod(String chaseNo, String nextIssueNo);
}
