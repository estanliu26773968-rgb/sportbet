package com.sportbet.slot.controller;

import com.sportbet.slot.domain.dto.ResultCallbackDTO;
import com.sportbet.slot.domain.vo.ResultCallbackVO;
import com.sportbet.slot.service.SlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SlotCallback", description = "第三方开奖回调（无JWT）")
@RestController
@RequestMapping("/third/slot")
public class SlotCallbackController {

    private final SlotService slotService;

    public SlotCallbackController(SlotService slotService) {
        this.slotService = slotService;
    }

    @Operation(summary = "开奖结果回调")
    @PostMapping("/result")
    public ResultCallbackVO result(@Valid @RequestBody ResultCallbackDTO request) {
        return slotService.handleResultCallback(request);
    }
}
