package com.sportbet.crypto.controller;

import com.sportbet.common.result.Result;
import com.sportbet.crypto.domain.dto.CryptoMockRechargeDTO;
import com.sportbet.crypto.domain.vo.CryptoMockRechargeVO;
import com.sportbet.crypto.service.CryptoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("!prod")
@Tag(name = "Crypto Mock", description = "开发环境 USDT 模拟充值（生产禁用）")
@RestController
@RequestMapping("/api/crypto/mock")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class CryptoMockController {

    private final CryptoService cryptoService;

    public CryptoMockController(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    @Operation(summary = "模拟 USDT 链上充值到账（仅 dev）")
    @PostMapping("/recharge")
    public Result<CryptoMockRechargeVO> mockRecharge(@Valid @RequestBody CryptoMockRechargeDTO request) {
        return Result.success(cryptoService.mockRecharge(currentUserId(), request));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
