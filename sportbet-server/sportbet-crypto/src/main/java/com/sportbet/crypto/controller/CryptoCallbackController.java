package com.sportbet.crypto.controller;

import com.sportbet.crypto.domain.dto.CryptoRechargeCallbackDTO;
import com.sportbet.crypto.domain.dto.CryptoWithdrawCallbackDTO;
import com.sportbet.crypto.domain.vo.CryptoCallbackVO;
import com.sportbet.crypto.service.CryptoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "CryptoCallback", description = "区块链回调（无JWT）")
@RestController
@RequestMapping("/third/crypto")
public class CryptoCallbackController {

    private final CryptoService cryptoService;

    public CryptoCallbackController(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    @Operation(summary = "充值链上回调")
    @PostMapping("/recharge/callback")
    public CryptoCallbackVO rechargeCallback(@Valid @RequestBody CryptoRechargeCallbackDTO request) {
        return cryptoService.handleRechargeCallback(request);
    }

    @Operation(summary = "提现链上回调")
    @PostMapping("/withdraw/callback")
    public CryptoCallbackVO withdrawCallback(@Valid @RequestBody CryptoWithdrawCallbackDTO request) {
        return cryptoService.handleWithdrawCallback(request);
    }
}
