package com.sportbet.wallet.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.wallet.domain.dto.LedgerQueryDTO;
import com.sportbet.wallet.domain.entity.WalletLedger;
import com.sportbet.wallet.domain.vo.LedgerHistoryVO;
import com.sportbet.wallet.domain.vo.LedgerVO;
import com.sportbet.wallet.mapper.WalletLedgerMapper;
import com.sportbet.wallet.service.WalletLedgerQueryService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

@Service
public class WalletLedgerQueryServiceImpl implements WalletLedgerQueryService {

    private static final Set<String> PAYMENT_LEDGER_TYPES = Set.of(
            "RECHARGE", "WITHDRAW", "CASINO_BET", "CASINO_SETTLE");

    private final WalletLedgerMapper walletLedgerMapper;

    public WalletLedgerQueryServiceImpl(WalletLedgerMapper walletLedgerMapper) {
        this.walletLedgerMapper = walletLedgerMapper;
    }

    @Override
    public PageResult<LedgerVO> queryLedgers(LedgerQueryDTO query) {
        LambdaQueryWrapper<WalletLedger> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(WalletLedger::getUserId, query.getUserId());
        }
        if (query.getBizType() != null) {
            wrapper.eq(WalletLedger::getBizType, query.getBizType().getCode());
        }
        if (StringUtils.hasText(query.getBizOrderNo())) {
            wrapper.eq(WalletLedger::getBizOrderNo, query.getBizOrderNo());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(WalletLedger::getCreatedAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(WalletLedger::getCreatedAt, query.getEndTime());
        }
        wrapper.orderByDesc(WalletLedger::getCreatedAt);

        Page<WalletLedger> page = walletLedgerMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()), wrapper);
        List<LedgerVO> records = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    public PageResult<LedgerHistoryVO> queryLedgerHistory(Long userId, Integer page, Integer size) {
        LambdaQueryWrapper<WalletLedger> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(WalletLedger::getUserId, userId);
        }
        wrapper.in(WalletLedger::getBizType, PAYMENT_LEDGER_TYPES);
        wrapper.orderByDesc(WalletLedger::getCreatedAt);

        Page<WalletLedger> pageResult = walletLedgerMapper.selectPage(
                new Page<>(page != null ? page : 1, size != null ? size : 20), wrapper);
        List<LedgerHistoryVO> records = pageResult.getRecords().stream()
                .map(this::toHistoryVO)
                .toList();
        return PageResult.of(pageResult.getTotal(), records);
    }

    @Override
    public LedgerVO getLedgerDetail(String ledgerNo) {
        WalletLedger ledger = walletLedgerMapper.selectOne(new LambdaQueryWrapper<WalletLedger>()
                .eq(WalletLedger::getLedgerNo, ledgerNo));
        if (ledger == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "流水不存在");
        }
        return toVO(ledger);
    }

    private LedgerVO toVO(WalletLedger ledger) {
        return LedgerVO.builder()
                .ledgerNo(ledger.getLedgerNo())
                .accountId(ledger.getAccountId())
                .userId(ledger.getUserId())
                .bizType(ledger.getBizType())
                .bizOrderNo(ledger.getBizOrderNo())
                .direction(ledger.getDirection())
                .amount(ledger.getAmount())
                .beforeAvailable(ledger.getBeforeAvailable())
                .afterAvailable(ledger.getAfterAvailable())
                .beforeFrozen(ledger.getBeforeFrozen())
                .afterFrozen(ledger.getAfterFrozen())
                .remark(ledger.getRemark())
                .createdAt(ledger.getCreatedAt())
                .build();
    }

    private LedgerHistoryVO toHistoryVO(WalletLedger ledger) {
        return LedgerHistoryVO.builder()
                .orderNo(ledger.getBizOrderNo())
                .bizType(ledger.getBizType())
                .amount(ledger.getAmount())
                .beforeBalance(ledger.getBeforeAvailable())
                .afterBalance(ledger.getAfterAvailable())
                .createdAt(ledger.getCreatedAt())
                .build();
    }
}
