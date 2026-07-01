package com.sportbet.casino.controller;

import com.sportbet.casino.domain.dto.ResultCallbackDTO;
import com.sportbet.casino.domain.vo.ResultCallbackVO;
import com.sportbet.casino.service.CasinoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "CasinoCallback", description = "开奖回调（无JWT）")
@RestController
@RequestMapping("/third/casino")
public class CasinoCallbackController {

    private final CasinoService casinoService;

    public CasinoCallbackController(CasinoService casinoService) {
        this.casinoService = casinoService;
    }

    @Operation(summary = "开奖结果回调")
    @PostMapping("/result")
    public ResultCallbackVO result(@Valid @RequestBody ResultCallbackDTO request) {
        return casinoService.handleResultCallback(request);
    }
}
