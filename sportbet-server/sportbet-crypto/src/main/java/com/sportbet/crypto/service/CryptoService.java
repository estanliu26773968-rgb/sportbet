package com.sportbet.crypto.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.crypto.domain.dto.CryptoHistoryQueryDTO;
import com.sportbet.crypto.domain.dto.CryptoMockRechargeDTO;
import com.sportbet.crypto.domain.dto.CryptoRechargeCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawDTO;
import com.sportbet.crypto.domain.vo.CryptoAddressVO;
import com.sportbet.crypto.domain.vo.CryptoCallbackVO;
import com.sportbet.crypto.domain.vo.CryptoMockRechargeVO;
import com.sportbet.crypto.domain.vo.CryptoRechargeVO;
import com.sportbet.crypto.domain.vo.CryptoWithdrawCreateVO;
import com.sportbet.crypto.domain.vo.CryptoWithdrawVO;

public interface CryptoService {

    CryptoAddressVO getAddress(Long userId, String chainType);

    CryptoWithdrawCreateVO createWithdraw(Long userId, CryptoWithdrawDTO request);

    PageResult<CryptoRechargeVO> rechargeHistory(Long userId, CryptoHistoryQueryDTO query);

    PageResult<CryptoWithdrawVO> withdrawHistory(Long userId, CryptoHistoryQueryDTO query);

    CryptoCallbackVO handleRechargeCallback(CryptoRechargeCallbackDTO request);

    CryptoCallbackVO handleWithdrawCallback(CryptoWithdrawCallbackDTO request);

    CryptoMockRechargeVO mockRecharge(Long userId, CryptoMockRechargeDTO request);
}
