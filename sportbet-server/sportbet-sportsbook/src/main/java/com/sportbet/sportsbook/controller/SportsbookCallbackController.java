package com.sportbet.sportsbook.controller;

import com.sportbet.sportsbook.domain.dto.ResultCallbackDTO;
import com.sportbet.sportsbook.domain.vo.ResultCallbackVO;
import com.sportbet.sportsbook.service.SportsbookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SportsbookCallback", description = "赛果同步回调（无JWT）")
@RestController
@RequestMapping("/third/sportsbook")
public class SportsbookCallbackController {

    private final SportsbookService sportsbookService;

    public SportsbookCallbackController(SportsbookService sportsbookService) {
        this.sportsbookService = sportsbookService;
    }

    @Operation(summary = "赛果同步")
    @PostMapping("/result")
    public ResultCallbackVO result(@Valid @RequestBody ResultCallbackDTO request) {
        return sportsbookService.handleResultCallback(request);
    }
}
