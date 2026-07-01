package com.sportbet.payment.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.payment.domain.dto.DepositCreateDTO;
import com.sportbet.payment.domain.dto.PaymentCallbackDTO;
import com.sportbet.payment.domain.dto.PaymentHistoryQueryDTO;
import com.sportbet.payment.domain.dto.RechargeCreateDTO;
import com.sportbet.payment.domain.dto.ReconciliationQueryDTO;
import com.sportbet.payment.domain.dto.WithdrawCreateDTO;
import com.sportbet.payment.domain.vo.DepositHistoryVO;
import com.sportbet.payment.domain.vo.DepositResultVO;
import com.sportbet.payment.domain.vo.PaymentCallbackVO;
import com.sportbet.payment.domain.vo.PaymentChannelVO;
import com.sportbet.payment.domain.vo.RechargeCreateVO;
import com.sportbet.payment.domain.vo.RechargeOrderVO;
import com.sportbet.payment.domain.vo.ReconciliationVO;
import com.sportbet.payment.domain.vo.WithdrawHistoryVO;
import com.sportbet.payment.domain.vo.WithdrawResultVO;

import java.util.List;

public interface PaymentService {

    RechargeCreateVO createRecharge(Long userId, String clientIp, RechargeCreateDTO request);

    DepositResultVO createDeposit(Long userId, String clientIp, DepositCreateDTO request);

    WithdrawResultVO createWithdraw(Long userId, String clientIp, WithdrawCreateDTO request);

    PageResult<DepositHistoryVO> listDepositHistory(Long userId, PaymentHistoryQueryDTO query);

    PageResult<WithdrawHistoryVO> listWithdrawHistory(Long userId, PaymentHistoryQueryDTO query);

    RechargeOrderVO getOrder(String orderNo, Long userId);

    List<PaymentChannelVO> listChannels();

    PaymentCallbackVO handleCallback(PaymentCallbackDTO request, String clientIp);

    PageResult<ReconciliationVO> listReconciliation(ReconciliationQueryDTO query);
}
