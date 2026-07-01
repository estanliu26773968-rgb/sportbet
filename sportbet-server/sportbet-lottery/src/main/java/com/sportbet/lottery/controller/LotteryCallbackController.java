package com.sportbet.lottery.controller;

import com.sportbet.lottery.domain.dto.ResultCallbackDTO;
import com.sportbet.lottery.domain.vo.ResultCallbackVO;
import com.sportbet.lottery.service.LotteryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "LotteryCallback", description = "彩票第三方开奖回调")
@RestController
@RequestMapping("/third/lottery")
public class LotteryCallbackController {

    private final LotteryService lotteryService;

    public LotteryCallbackController(LotteryService lotteryService) {
        this.lotteryService = lotteryService;
    }

    @Operation(summary = "开奖结果回调")
    @PostMapping("/result")
    public ResultCallbackVO result(@Valid @RequestBody ResultCallbackDTO request) {
        return lotteryService.handleResultCallback(request);
    }
}
