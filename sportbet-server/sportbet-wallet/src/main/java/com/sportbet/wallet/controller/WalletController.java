package com.sportbet.wallet.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.wallet.domain.dto.BalanceQueryDTO;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.dto.LedgerQueryDTO;
import com.sportbet.wallet.domain.vo.BalanceVO;
import com.sportbet.wallet.domain.vo.LedgerHistoryVO;
import com.sportbet.wallet.domain.vo.LedgerResult;
import com.sportbet.wallet.domain.vo.LedgerVO;
import com.sportbet.wallet.domain.vo.WalletPortfolioVO;
import com.sportbet.wallet.service.LedgerService;
import com.sportbet.wallet.service.WalletAccountService;
import com.sportbet.wallet.service.WalletLedgerQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Wallet", description = "统一钱包/账本接口")
@RestController
@RequestMapping("/api/wallet")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class WalletController {

    private final LedgerService ledgerService;
    private final WalletAccountService walletAccountService;
    private final WalletLedgerQueryService walletLedgerQueryService;

    public WalletController(LedgerService ledgerService,
                            WalletAccountService walletAccountService,
                            WalletLedgerQueryService walletLedgerQueryService) {
        this.ledgerService = ledgerService;
        this.walletAccountService = walletAccountService;
        this.walletLedgerQueryService = walletLedgerQueryService;
    }

    @Operation(summary = "查询余额")
    @PostMapping("/balance")
    public Result<BalanceVO> balance(@Valid @RequestBody BalanceQueryDTO request) {
        return Result.success(walletAccountService.queryBalance(request));
    }

    @Operation(summary = "多钱包资产概览")
    @GetMapping("/portfolio")
    public Result<WalletPortfolioVO> portfolio(@RequestParam Long userId) {
        return Result.success(walletAccountService.queryPortfolio(userId));
    }

    @Operation(summary = "充值入账")
    @PostMapping("/recharge")
    public Result<LedgerResult> recharge(@Valid @RequestBody LedgerCommand command) {
        return Result.success(ledgerService.recharge(command));
    }

    @Operation(summary = "提现扣款")
    @PostMapping("/withdraw")
    public Result<LedgerResult> withdraw(@Valid @RequestBody LedgerCommand command) {
        return Result.success(ledgerService.withdraw(command));
    }

    @Operation(summary = "冻结余额")
    @PostMapping("/freeze")
    public Result<LedgerResult> freeze(@Valid @RequestBody LedgerCommand command) {
        return Result.success(ledgerService.freeze(command));
    }

    @Operation(summary = "解冻余额")
    @PostMapping("/unfreeze")
    public Result<LedgerResult> unfreeze(@Valid @RequestBody LedgerCommand command) {
        return Result.success(ledgerService.unfreeze(command));
    }

    @Operation(summary = "结算派彩")
    @PostMapping("/settle")
    public Result<LedgerResult> settle(@Valid @RequestBody LedgerCommand command) {
        return Result.success(ledgerService.settle(command));
    }

    @Operation(summary = "账变流水分页查询")
    @GetMapping("/ledger")
    public Result<PageResult<LedgerVO>> ledger(LedgerQueryDTO query) {
        return Result.success(walletLedgerQueryService.queryLedgers(query));
    }

    @Operation(summary = "资金流水（充值/提现/下注/结算）")
    @GetMapping("/ledger/history")
    public Result<PageResult<LedgerHistoryVO>> ledgerHistory(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        return Result.success(walletLedgerQueryService.queryLedgerHistory(currentUserId(), page, size));
    }

    @Operation(summary = "流水详情")
    @GetMapping("/detail")
    public Result<LedgerVO> detail(@RequestParam String ledgerNo) {
        return Result.success(walletLedgerQueryService.getLedgerDetail(ledgerNo));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
