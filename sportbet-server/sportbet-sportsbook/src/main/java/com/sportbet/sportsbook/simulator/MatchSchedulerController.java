package com.sportbet.sportsbook.simulator;

import com.sportbet.common.result.Result;
import com.sportbet.sportsbook.domain.vo.MatchSchedulerStatusVO;
import com.sportbet.sportsbook.domain.vo.MatchSimulatorStateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "MatchScheduler", description = "比赛生命周期调度器（dev/test，无JWT）")
@RestController
@RequestMapping({"/dev/sportsbook/scheduler", "/third/sportsbook/scheduler"})
@RequiredArgsConstructor
@ConditionalOnProperty(name = "sportbet.sportsbook.simulator-enabled", havingValue = "true", matchIfMissing = true)
public class MatchSchedulerController {

    private final MatchScheduler matchScheduler;
    private final MatchSimulatorService matchSimulatorService;

    @Operation(summary = "调度器状态")
    @GetMapping("/status")
    public Result<MatchSchedulerStatusVO> status() {
        return Result.success(matchScheduler.status());
    }

    @Operation(summary = "启动自动调度循环")
    @PostMapping("/start")
    public Result<MatchSchedulerStatusVO> start() {
        matchScheduler.startAutoScheduler();
        return Result.success(matchScheduler.status());
    }

    @Operation(summary = "停止自动调度循环（pytest 可关闭）")
    @PostMapping("/stop")
    public Result<MatchSchedulerStatusVO> stop() {
        matchScheduler.stopAutoScheduler();
        return Result.success(matchScheduler.status());
    }

    @Operation(summary = "手动触发一轮调度（所有 eligible 赛事）")
    @PostMapping("/trigger")
    public Result<MatchSchedulerStatusVO> triggerAll() {
        return Result.success(matchScheduler.triggerAll());
    }

    @Operation(summary = "手动触发单场比赛调度")
    @PostMapping("/match/{matchId}/trigger")
    public Result<MatchSimulatorStateVO> triggerMatch(@PathVariable Long matchId) {
        return Result.success(matchScheduler.triggerMatch(matchId));
    }

    @Operation(summary = "武装赛事：startTime=now，等待 Rule A 自动开球")
    @PostMapping("/match/{matchId}/arm")
    public Result<MatchSimulatorStateVO> arm(@PathVariable Long matchId) {
        return Result.success(matchSimulatorService.armForSchedule(matchId));
    }
}
