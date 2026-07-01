package com.sportbet.crypto.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.crypto.domain.dto.CryptoHistoryQueryDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawDTO;
import com.sportbet.crypto.domain.vo.CryptoAddressVO;
import com.sportbet.crypto.domain.vo.CryptoRechargeVO;
import com.sportbet.crypto.domain.vo.CryptoWithdrawCreateVO;
import com.sportbet.crypto.domain.vo.CryptoWithdrawVO;
import com.sportbet.crypto.service.CryptoService;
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

@Tag(name = "Crypto", description = "USDT数字货币充提")
@RestController
@RequestMapping("/api/crypto")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class CryptoController {

    private final CryptoService cryptoService;

    public CryptoController(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    @Operation(summary = "获取充值地址")
    @GetMapping("/address")
    public Result<CryptoAddressVO> address(@RequestParam String chainType) {
        return Result.success(cryptoService.getAddress(currentUserId(), chainType));
    }

    @Operation(summary = "USDT提现申请")
    @PostMapping("/withdraw")
    public Result<CryptoWithdrawCreateVO> withdraw(@Valid @RequestBody CryptoWithdrawDTO request) {
        return Result.success(cryptoService.createWithdraw(currentUserId(), request));
    }

    @Operation(summary = "充值记录")
    @GetMapping("/recharge/history")
    public Result<PageResult<CryptoRechargeVO>> rechargeHistory(CryptoHistoryQueryDTO query) {
        return Result.success(cryptoService.rechargeHistory(currentUserId(), query));
    }

    @Operation(summary = "提现记录")
    @GetMapping("/withdraw/history")
    public Result<PageResult<CryptoWithdrawVO>> withdrawHistory(CryptoHistoryQueryDTO query) {
        return Result.success(cryptoService.withdrawHistory(currentUserId(), query));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
