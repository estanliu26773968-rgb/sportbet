package com.sportbet.finance.support;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.crypto.domain.entity.CryptoWithdraw;
import com.sportbet.crypto.domain.enums.CryptoWithdrawStatus;
import com.sportbet.crypto.mapper.CryptoWithdrawMapper;
import com.sportbet.payment.domain.entity.WithdrawOrder;
import com.sportbet.payment.domain.enums.WithdrawOrderStatus;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.domain.enums.SettleType;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class FinanceWithdrawSupport {

    private final WithdrawOrderMapper withdrawOrderMapper;
    private final CryptoWithdrawMapper cryptoWithdrawMapper;
    private final LedgerService ledgerService;

    public FinanceWithdrawSupport(WithdrawOrderMapper withdrawOrderMapper,
                                  CryptoWithdrawMapper cryptoWithdrawMapper,
                                  LedgerService ledgerService) {
        this.withdrawOrderMapper = withdrawOrderMapper;
        this.cryptoWithdrawMapper = cryptoWithdrawMapper;
        this.ledgerService = ledgerService;
    }

    public void approveFiat(String orderNo, Long operatorId, String remark) {
        WithdrawOrder order = withdrawOrderMapper.selectByOrderNoForUpdate(orderNo);
        if (order == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        if (WithdrawOrderStatus.fromCode(order.getStatus()) != WithdrawOrderStatus.PENDING_AUDIT) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可审核通过");
        }
        order.setStatus(WithdrawOrderStatus.APPROVED.getCode());
        order.setAuditUserId(operatorId);
        order.setAuditRemark(remark);
        order.setAuditAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        withdrawOrderMapper.updateById(order);
    }

    public void rejectFiat(String orderNo, Long operatorId, String remark) {
        WithdrawOrder order = withdrawOrderMapper.selectByOrderNoForUpdate(orderNo);
        if (order == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        if (WithdrawOrderStatus.fromCode(order.getStatus()) != WithdrawOrderStatus.PENDING_AUDIT) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可拒绝");
        }
        unfreezeFiat(order, remark);
        order.setStatus(WithdrawOrderStatus.REJECTED.getCode());
        order.setAuditUserId(operatorId);
        order.setAuditRemark(remark);
        order.setAuditAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        withdrawOrderMapper.updateById(order);
    }

    public LedgerResult markPaidFiat(String orderNo, Long operatorId, String remark) {
        WithdrawOrder order = withdrawOrderMapper.selectByOrderNoForUpdate(orderNo);
        if (order == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        WithdrawOrderStatus current = WithdrawOrderStatus.fromCode(order.getStatus());
        if (current != WithdrawOrderStatus.APPROVED && current != WithdrawOrderStatus.PAYING) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅审核通过或打款中订单可确认打款");
        }
        LedgerResult result = settleFiat(order, remark, operatorId);
        order.setStatus(WithdrawOrderStatus.SUCCESS.getCode());
        order.setDebitLedgerId(result.getLedgerId());
        order.setActualAmount(resolveActualAmount(order));
        order.setPaidAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        withdrawOrderMapper.updateById(order);
        return result;
    }

    public void approveCrypto(String orderNo, Long operatorId, String remark) {
        CryptoWithdraw w = cryptoWithdrawMapper.selectByWithdrawNoForUpdate(orderNo);
        if (w == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        if (CryptoWithdrawStatus.fromCode(w.getStatus()) != CryptoWithdrawStatus.PENDING_AUDIT) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可审核通过");
        }
        w.setStatus(CryptoWithdrawStatus.APPROVED.getCode());
        w.setAuditUserId(operatorId);
        w.setFailReason(remark);
        w.setUpdatedAt(LocalDateTime.now());
        cryptoWithdrawMapper.updateById(w);
    }

    public void rejectCrypto(String orderNo, Long operatorId, String remark) {
        CryptoWithdraw w = cryptoWithdrawMapper.selectByWithdrawNoForUpdate(orderNo);
        if (w == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        if (CryptoWithdrawStatus.fromCode(w.getStatus()) != CryptoWithdrawStatus.PENDING_AUDIT) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核订单可拒绝");
        }
        unfreezeCrypto(w, remark);
        w.setStatus(CryptoWithdrawStatus.REJECTED.getCode());
        w.setAuditUserId(operatorId);
        w.setFailReason(remark);
        w.setUpdatedAt(LocalDateTime.now());
        cryptoWithdrawMapper.updateById(w);
    }

    public LedgerResult markPaidCrypto(String orderNo, Long operatorId, String remark) {
        CryptoWithdraw w = cryptoWithdrawMapper.selectByWithdrawNoForUpdate(orderNo);
        if (w == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        CryptoWithdrawStatus current = CryptoWithdrawStatus.fromCode(w.getStatus());
        if (current != CryptoWithdrawStatus.APPROVED && current != CryptoWithdrawStatus.BROADCASTING) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅审核通过或广播中订单可确认打款");
        }
        LedgerResult result = settleCrypto(w, remark, operatorId);
        w.setStatus(CryptoWithdrawStatus.SUCCESS.getCode());
        w.setDebitLedgerId(result.getLedgerId());
        w.setUpdatedAt(LocalDateTime.now());
        cryptoWithdrawMapper.updateById(w);
        return result;
    }

    private void unfreezeFiat(WithdrawOrder order, String remark) {
        if (order.getFreezeLedgerId() == null) return;
        LedgerCommand cmd = buildFiatCmd(order, resolveFiatFrozen(order),
                "FIN-FIAT-UNFREEZE-" + order.getOrderNo(), remark);
        ledgerService.unfreeze(cmd);
    }

    private LedgerResult settleFiat(WithdrawOrder order, String remark, Long operatorId) {
        LedgerCommand cmd = buildFiatCmd(order, resolveFiatFrozen(order),
                "FIN-FIAT-SETTLE-" + order.getOrderNo(), remark);
        cmd.setSettleType(SettleType.LOSE);
        cmd.setOperatorId(operatorId);
        return ledgerService.settle(cmd);
    }

    private void unfreezeCrypto(CryptoWithdraw w, String remark) {
        if (w.getFreezeLedgerId() == null) return;
        LedgerCommand cmd = buildCryptoCmd(w, resolveCryptoFrozen(w),
                "FIN-CRYPTO-UNFREEZE-" + w.getWithdrawNo(), remark);
        ledgerService.unfreeze(cmd);
    }

    private LedgerResult settleCrypto(CryptoWithdraw w, String remark, Long operatorId) {
        LedgerCommand cmd = buildCryptoCmd(w, resolveCryptoFrozen(w),
                "FIN-CRYPTO-SETTLE-" + w.getWithdrawNo(), remark);
        cmd.setSettleType(SettleType.LOSE);
        cmd.setOperatorId(operatorId);
        return ledgerService.settle(cmd);
    }

    private LedgerCommand buildFiatCmd(WithdrawOrder order, BigDecimal amount, String key, String remark) {
        LedgerCommand cmd = new LedgerCommand();
        cmd.setIdempotentKey(key);
        cmd.setUserId(order.getUserId());
        cmd.setAccountType(AccountType.FIAT);
        cmd.setCurrency(StringUtils.hasText(order.getCurrency()) ? order.getCurrency() : "CNY");
        cmd.setBizType(LedgerBizType.WITHDRAW);
        cmd.setBizOrderNo(order.getOrderNo());
        cmd.setAmount(amount);
        cmd.setRemark(remark);
        return cmd;
    }

    private LedgerCommand buildCryptoCmd(CryptoWithdraw w, BigDecimal amount, String key, String remark) {
        LedgerCommand cmd = new LedgerCommand();
        cmd.setIdempotentKey(key);
        cmd.setUserId(w.getUserId());
        cmd.setAccountType(AccountType.USDT);
        cmd.setCurrency("USDT");
        cmd.setChainType(w.getChainType());
        cmd.setBizType(LedgerBizType.USDT_WITHDRAW);
        cmd.setBizOrderNo(w.getWithdrawNo());
        cmd.setAmount(amount);
        cmd.setRemark(remark);
        return cmd;
    }

    private BigDecimal resolveFiatFrozen(WithdrawOrder order) {
        BigDecimal fee = order.getFee() != null ? order.getFee() : BigDecimal.ZERO;
        return order.getAmount().add(fee);
    }

    private BigDecimal resolveCryptoFrozen(CryptoWithdraw w) {
        BigDecimal fee = w.getFee() != null ? w.getFee() : BigDecimal.ZERO;
        return w.getAmount().add(fee);
    }

    private BigDecimal resolveActualAmount(WithdrawOrder order) {
        if (order.getActualAmount() != null) return order.getActualAmount();
        BigDecimal fee = order.getFee() != null ? order.getFee() : BigDecimal.ZERO;
        return order.getAmount().subtract(fee);
    }
}
